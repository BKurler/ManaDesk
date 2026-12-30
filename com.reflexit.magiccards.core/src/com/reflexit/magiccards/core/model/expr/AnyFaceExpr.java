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
package com.reflexit.magiccards.core.model.expr;

import com.reflexit.magiccards.core.model.CardFaces;
import com.reflexit.magiccards.core.model.IMagicCard;
import com.reflexit.magiccards.core.model.MagicCardFilter;
import com.reflexit.magiccards.core.model.abs.ICardField;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizer;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizer.SearchToken;
import com.reflexit.magiccards.core.model.utils.SearchStringTokenizer.TokenType;

/** True when the expression is true for one face of the card at least. */
public class AnyFaceExpr extends Expr {
	private final Expr expr;

	public AnyFaceExpr(Expr expr) {
		if (expr == null)
			throw new NullPointerException();
		this.expr = expr;
	}

	/**
	 * {@link BinaryExpr#textSearch} over every face: a word is found when one face has it, and an excluded word
	 * ({@code -word}) must be on none.
	 */
	public static Expr textSearch(ICardField field, String text) {
		SearchStringTokenizer tokenizer = new SearchStringTokenizer();
		tokenizer.init(text);
		SearchToken token;
		Expr res = Expr.EMPTY;
		while ((token = tokenizer.nextToken()) != null) {
			boolean not = token.getType() == TokenType.NOT;
			if (not) {
				token = tokenizer.nextToken();
				if (token == null)
					break;
			}
			Expr cur = new AnyFaceExpr(MagicCardFilter.tokenSearch(field, token));
			res = res.and(not ? new NotExpr(cur) : cur);
		}
		return res;
	}

	@Override
	public boolean evaluate(Object o) {
		if (expr.evaluate(o))
			return true;
		if (o instanceof IMagicCard) {
			for (IMagicCard face : CardFaces.otherFaces((IMagicCard) o)) {
				if (expr.evaluate(face))
					return true;
			}
		}
		return false;
	}

	@Override
	public String toString() {
		return "ANY_FACE (" + expr + ")";
	}

	@Override
	public int hashCode() {
		return 31 * expr.hashCode() + 1;
	}

	@Override
	public boolean equals(Object obj) {
		return this == obj || obj instanceof AnyFaceExpr && expr.equals(((AnyFaceExpr) obj).expr);
	}
}
