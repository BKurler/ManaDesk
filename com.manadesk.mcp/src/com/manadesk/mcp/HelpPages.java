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
package com.manadesk.mcp;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;

/** ManaDesk's help as plain text: the pages of its table of contents, found by words. */
class HelpPages {
	static final String PLUGIN = "com.reflexit.magiccards.help";

	/** A page of the help; {@code id} is its path without "html/" and ".html". */
	static class Page {
		final String id;
		final String title;

		Page(String id, String title) {
			this.id = id;
			this.title = title;
		}
	}

	private static final Pattern TOPIC = Pattern.compile("<topic\\s+label=\"([^\"]*)\"\\s+href=\"html/([^\"#]+)\\.html\"");
	private static final Pattern LINK = Pattern.compile("(?s)<a\\s[^>]*href=\"([^\"#:]+)\\.html(?:#[^\"]*)?\"[^>]*>(.*?)</a>");
	private static final Pattern NUMBERED = Pattern.compile("&#(\\d+);");

	/** Gives the text of a file of the help plug-in, or {@code null}. */
	private final Function<String, String> files;

	HelpPages(Function<String, String> files) {
		this.files = files;
	}

	static HelpPages installed() {
		return new HelpPages(HelpPages::fromPlugin);
	}

	private static String fromPlugin(String path) {
		Bundle bundle = Platform.getBundle(PLUGIN);
		URL url = bundle == null ? null : bundle.getEntry(path);
		if (url == null)
			return null;
		try (InputStream in = url.openStream()) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			return null;
		}
	}

	/** The pages in the order of the table of contents. */
	List<Page> pages() {
		String toc = files.apply("toc.xml");
		if (toc == null)
			throw new IllegalStateException("the help of ManaDesk is not installed");
		Map<String, Page> res = new LinkedHashMap<>();
		Matcher m = TOPIC.matcher(toc);
		while (m.find())
			res.put(m.group(2), new Page(m.group(2), decode(m.group(1)))); // a section repeats its first page
		return new ArrayList<>(res.values());
	}

	/** The text of a page of the table of contents, or {@code null}: no other file can be asked for. */
	String text(String id) {
		for (Page page : pages()) {
			if (page.id.equals(id)) {
				String html = files.apply("html/" + id + ".html");
				return html == null ? null : toText(id, html);
			}
		}
		return null;
	}

	static String toText(String id, String html) {
		String text = html.replaceAll("(?s)<!--.*?-->", "").replaceAll("(?s)<(head|script|style)\\b.*?</\\1>", "");
		text = text.replaceAll("\\s+", " ");
		Matcher m = LINK.matcher(text);
		StringBuffer linked = new StringBuffer();
		while (m.find()) {
			String target = resolve(id, m.group(1));
			m.appendReplacement(linked, Matcher.quoteReplacement(m.group(2) + " [help page " + target + "]"));
		}
		m.appendTail(linked);
		text = linked.toString().replaceAll("<h[1-6][^>]*>", "\n\n# ").replaceAll("<li[^>]*>", "\n- ")
				.replaceAll("</t[dh]>\\s*<t[dh][^>]*>", " | ").replaceAll("<(p|tr|br|div|ul|ol|table|pre)\\b[^>]*>", "\n")
				.replaceAll("</(h[1-6]|p|ul|ol|table)>", "\n").replaceAll("<[^>]*>", "");
		return decode(text).replaceAll("[ \t]+", " ").replaceAll(" ?\n ?", "\n").replaceAll("\n{3,}", "\n\n").trim();
	}

	/** The id of a page linked from the page {@code from}. */
	static String resolve(String from, String relative) {
		List<String> parts = new ArrayList<>();
		for (String part : from.split("/"))
			parts.add(part);
		parts.remove(parts.size() - 1);
		for (String part : relative.split("/")) {
			if (part.equals("..")) {
				if (!parts.isEmpty())
					parts.remove(parts.size() - 1);
			} else if (!part.equals(".")) {
				parts.add(part);
			}
		}
		return String.join("/", parts);
	}

	private static String decode(String text) {
		Matcher m = NUMBERED.matcher(text);
		StringBuffer res = new StringBuffer();
		while (m.find())
			m.appendReplacement(res, Matcher.quoteReplacement(
					new String(Character.toChars(Integer.parseInt(m.group(1))))));
		m.appendTail(res);
		return res.toString().replace("&mdash;", "-").replace("&ndash;", "-").replace("&middot;", "-")
				.replace("&rarr;", "->").replace("&larr;", "<-").replace("&hellip;", "...").replace("&nbsp;", " ")
				.replace("&times;", "x").replace("&euro;", "\u20AC").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
				.replace("&amp;", "&");
	}

	/**
	 * The pages that hold the words, best first: those with all of them, else those with any. A word in the title
	 * counts most.
	 */
	List<Page> search(String query, int max) {
		List<String> words = new ArrayList<>();
		for (String word : query.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
			if (word.length() > 1)
				words.add(word);
		List<Page> all = new ArrayList<>();
		List<Page> any = new ArrayList<>();
		Map<Page, Integer> score = new LinkedHashMap<>();
		for (Page page : pages()) {
			String title = page.title.toLowerCase(Locale.ROOT);
			String body = String.valueOf(text(page.id)).toLowerCase(Locale.ROOT);
			int found = 0;
			int points = 0;
			for (String word : words) {
				int times = 0;
				for (int at = body.indexOf(word); at >= 0 && times < 10; at = body.indexOf(word, at + 1))
					times++;
				boolean inTitle = title.contains(word);
				if (inTitle || times > 0)
					found++;
				points += times + (inTitle ? 20 : 0);
			}
			if (found == 0)
				continue;
			score.put(page, Integer.valueOf(points));
			any.add(page);
			if (found == words.size())
				all.add(page);
		}
		List<Page> res = all.isEmpty() ? any : all;
		res.sort((a, b) -> score.get(b).compareTo(score.get(a)));
		return res.size() > max ? res.subList(0, max) : res;
	}
}
