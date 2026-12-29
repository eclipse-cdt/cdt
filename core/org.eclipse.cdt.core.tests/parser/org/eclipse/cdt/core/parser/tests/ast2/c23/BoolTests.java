/*******************************************************************************
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.c23;

import static org.eclipse.cdt.core.parser.ParserLanguage.C;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.cdt.core.dom.ast.IASTEqualsInitializer;
import org.eclipse.cdt.core.dom.ast.IASTLiteralExpression;
import org.eclipse.cdt.core.dom.ast.IASTSimpleDeclSpecifier;
import org.eclipse.cdt.core.dom.ast.IASTSimpleDeclaration;
import org.eclipse.cdt.core.dom.ast.IASTTranslationUnit;
import org.eclipse.cdt.core.dom.ast.IBasicType;
import org.eclipse.cdt.core.dom.ast.IBasicType.Kind;
import org.eclipse.cdt.core.parser.ScannerInfo;
import org.eclipse.cdt.core.parser.tests.ast2.AST2TestBase;
import org.eclipse.cdt.internal.core.dom.parser.ValueFactory;
import org.junit.jupiter.api.Test;

public class BoolTests extends AST2TestBase {
	@Override
	public ScannerInfo createTestScannerInfo(ScannerKind scannerKind) {
		ScannerInfo defaults = createScannerInfo(scannerKind);
		Map<String, String> symbols = new HashMap<>(defaults.getDefinedSymbols());
		symbols.put("__STDC_VERSION__", "202311L");
		return new ScannerInfo(symbols, defaults.getIncludePaths());
	}

	@Test
	public void testBoolKeyword() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings("bool value;", C);
		IASTSimpleDeclaration declaration = getDeclaration(tu, 0);
		IASTSimpleDeclSpecifier specifier = assertInstanceOf(IASTSimpleDeclSpecifier.class,
				declaration.getDeclSpecifier());
		assertEquals(IASTSimpleDeclSpecifier.t_bool, specifier.getType());
	}

	@Test
	public void testLegacyBoolKeyword() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings("_Bool value;", C);
		IASTSimpleDeclaration declaration = getDeclaration(tu, 0);
		IASTSimpleDeclSpecifier specifier = assertInstanceOf(IASTSimpleDeclSpecifier.class,
				declaration.getDeclSpecifier());
		assertEquals(IASTSimpleDeclSpecifier.t_bool, specifier.getType());
	}

	@Test
	public void testTrueLiteral() throws Exception {
		assertBooleanLiteral("true", IASTLiteralExpression.lk_true, 1);
	}

	@Test
	public void testFalseLiteral() throws Exception {
		assertBooleanLiteral("false", IASTLiteralExpression.lk_false, 0);
	}

	private void assertBooleanLiteral(String spelling, int expectedKind, long expectedValue) throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings("_Bool value = " + spelling + ";", C);
		IASTSimpleDeclaration declaration = getDeclaration(tu, 0);
		IASTEqualsInitializer initializer = assertInstanceOf(IASTEqualsInitializer.class,
				declaration.getDeclarators()[0].getInitializer());
		IASTLiteralExpression literal = assertInstanceOf(IASTLiteralExpression.class, initializer.getInitializerClause());
		assertEquals(expectedKind, literal.getKind());
		IBasicType type = assertInstanceOf(IBasicType.class, literal.getExpressionType());
		assertEquals(Kind.eBoolean, type.getKind());
		Number value = ValueFactory.create(literal).numberValue();
		assertNotNull(value);
		assertEquals(expectedValue, value.longValue());
	}
}
