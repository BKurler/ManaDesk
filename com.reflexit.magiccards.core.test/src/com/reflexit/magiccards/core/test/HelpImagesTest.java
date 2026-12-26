/*******************************************************************************
 * Copyright (c) 2026 Rémi Dutil.
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v2.0 which accompanies
 * this distribution, and is available at:
 *   https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.html
 *
 * Contributors:
 *     Rémi Dutil - created for ManaDesk
 *******************************************************************************/
package com.reflexit.magiccards.core.test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;

import junit.framework.TestCase;

/**
 * The pictures of the online help exist and are intact. A page can point to a picture that was never captured, and a tool
 * that converts line endings damages a PNG: the help then shows an empty box. The files are read from the help project, next to this one: tests run from this project's folder.
 */
public class HelpImagesTest extends TestCase {
	private static final File HELP = new File("../com.reflexit.magiccards.help/html");
	private static final byte[] SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n' };

	public void testEveryHelpPictureIsIntact() throws IOException {
		assertTrue("Help pages not found at " + HELP.getAbsolutePath(), HELP.isDirectory());
		List<Path> pictures;
		try (Stream<Path> files = Files.walk(HELP.toPath())) {
			pictures = files.filter(p -> p.toString().toLowerCase().endsWith(".png")).collect(Collectors.toList());
		}
		assertFalse("no picture found", pictures.isEmpty());
		StringBuilder damaged = new StringBuilder();
		for (Path picture : pictures) {
			String problem = problem(Files.readAllBytes(picture));
			if (problem != null)
				damaged.append('\n').append(picture.getFileName()).append(": ").append(problem);
		}
		assertEquals("damaged help pictures", "", damaged.toString());
	}

	public void testEveryPictureThePagesShowExists() throws IOException {
		assertTrue("Help pages not found at " + HELP.getAbsolutePath(), HELP.isDirectory());
		List<Path> pages;
		try (Stream<Path> files = Files.walk(HELP.toPath())) {
			pages = files.filter(p -> p.toString().endsWith(".html")).collect(Collectors.toList());
		}
		StringBuilder missing = new StringBuilder();
		int found = 0;
		for (Path page : pages) {
			for (String source : pictureSources(new String(Files.readAllBytes(page), StandardCharsets.UTF_8))) {
				found++;
				if (!existsWithThisCase(page.getParent(), source))
					missing.append('\n').append(page.getFileName()).append(": ").append(source);
			}
		}
		assertTrue("no picture referenced by the pages", found > 0);
		assertEquals("missing help pictures (file names are case-sensitive)", "", missing.toString());
	}

	public void testPictureSourcesOfAPage() {
		String page = "<p><img src=\"../images/a.png\" alt=\"a\"></p>\n<IMG alt='b'\n SRC='b.gif'>"
				+ "<!-- <img src=\"old.png\"> --><a href=\"c.png\">c</a>";
		assertEquals(Arrays.asList("../images/a.png", "b.gif"), pictureSources(page));
	}

	public void testAPictureNameMustMatchItsCase() throws IOException {
		Path folder = Files.createTempDirectory("help-images");
		Path picture = Files.createFile(Files.createDirectory(folder.resolve("images")).resolve("shot.png"));
		try {
			assertTrue(existsWithThisCase(folder, "images/shot.png"));
			assertTrue(existsWithThisCase(folder.resolve("images"), "../images/shot.png"));
			assertFalse(existsWithThisCase(folder, "images/Shot.png"));
			assertFalse(existsWithThisCase(folder, "Images/shot.png"));
			assertFalse(existsWithThisCase(folder, "images/other.png"));
		} finally {
			Files.delete(picture);
			Files.delete(picture.getParent());
			Files.delete(folder);
		}
	}

	public void testAnIntactPictureHasNoProblem() throws IOException {
		assertNull(problem(png()));
	}

	public void testConvertedLineEndingsAreDetected() throws IOException {
		byte[] converted = new String(png(), StandardCharsets.ISO_8859_1).replace("\n", "\r\n")
				.getBytes(StandardCharsets.ISO_8859_1);
		assertNotNull(problem(converted));
	}

	public void testDamagedAndCutPicturesAreDetected() throws IOException {
		byte[] changed = png();
		changed[SIGNATURE.length + 8]++; // inside the first chunk: its checksum no longer matches
		assertNotNull(problem(changed));
		byte[] intact = png();
		assertNotNull(problem(Arrays.copyOf(intact, intact.length - 1)));
	}

	private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
	private static final Pattern PICTURE = Pattern.compile("<img\\s[^>]*?\\bsrc\\s*=\\s*([\"'])(.*?)\\1",
			Pattern.CASE_INSENSITIVE);

	/** The {@code src} of each picture of a page, comments left out. */
	static List<String> pictureSources(String html) {
		List<String> sources = new ArrayList<>();
		Matcher m = PICTURE.matcher(COMMENT.matcher(html).replaceAll(""));
		while (m.find())
			sources.add(m.group(2));
		return sources;
	}

	/**
	 * Whether the file a page in {@code folder} points to exists under exactly that name: Windows ignores the case,
	 * Linux and macOS do not.
	 */
	static boolean existsWithThisCase(Path folder, String relative) throws IOException {
		Path current = folder;
		for (String name : relative.split("/")) {
			if ("..".equals(name)) {
				current = current.getParent();
				continue;
			}
			try (Stream<Path> children = Files.list(current)) {
				if (children.noneMatch(c -> c.getFileName().toString().equals(name)))
					return false;
			}
			current = current.resolve(name);
		}
		return true;
	}

	/** What is wrong with these PNG bytes, or {@code null}: the signature, then each chunk's length and checksum. */
	static String problem(byte[] png) {
		if (png.length < SIGNATURE.length || !Arrays.equals(Arrays.copyOf(png, SIGNATURE.length), SIGNATURE))
			return "not a PNG signature (line endings converted?)";
		ByteBuffer data = ByteBuffer.wrap(png);
		data.position(SIGNATURE.length);
		while (data.remaining() >= 12) {
			int length = data.getInt();
			if (length < 0 || length > data.remaining() - 8)
				return "a part is cut short or has a wrong length";
			CRC32 crc = new CRC32();
			crc.update(png, data.position(), length + 4); // type and content
			String type = new String(png, data.position(), 4, StandardCharsets.ISO_8859_1);
			data.position(data.position() + length + 4);
			if (data.getInt() != (int) crc.getValue())
				return "wrong checksum in its " + type + " part";
			if ("IEND".equals(type))
				return null;
		}
		return "its end is missing";
	}

	/** A small well formed PNG structure (the content need not be a picture), with line feeds in it. */
	private static byte[] png() throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(bytes);
		out.write(SIGNATURE);
		chunk(out, "IDAT", new byte[] { 1, '\n', 2 });
		chunk(out, "IEND", new byte[0]);
		return bytes.toByteArray();
	}

	private static void chunk(DataOutputStream out, String type, byte[] content) throws IOException {
		byte[] name = type.getBytes(StandardCharsets.ISO_8859_1);
		CRC32 crc = new CRC32();
		crc.update(name);
		crc.update(content);
		out.writeInt(content.length);
		out.write(name);
		out.write(content);
		out.writeInt((int) crc.getValue());
	}
}
