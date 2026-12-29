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

import java.util.HashMap;
import java.util.Map;

import org.eclipse.cdt.core.dom.ast.IASTDeclarator;
import org.eclipse.cdt.core.dom.ast.IASTSimpleDeclaration;
import org.eclipse.cdt.core.dom.ast.IASTTranslationUnit;
import org.eclipse.cdt.core.parser.ScannerInfo;
import org.eclipse.cdt.core.parser.tests.ast2.AST2TestBase;
import org.junit.jupiter.api.Test;

public class PreC23BoolTests extends AST2TestBase {
	@Override
	public ScannerInfo createTestScannerInfo(ScannerKind scannerKind) {
		ScannerInfo defaults = createScannerInfo(scannerKind);
		Map<String, String> symbols = new HashMap<>(defaults.getDefinedSymbols());
		symbols.put("__STDC_VERSION__", "201710L");
		return new ScannerInfo(symbols, defaults.getIncludePaths());
	}

	@Test
	public void testBoolTrueFalseAreIdentifiers() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings("int bool, true, false;", C);
		IASTSimpleDeclaration declaration = getDeclaration(tu, 0);
		IASTDeclarator[] declarators = declaration.getDeclarators();
		assertEquals(3, declarators.length);
		assertEquals("bool", declarators[0].getName().toString());
		assertEquals("true", declarators[1].getName().toString());
		assertEquals("false", declarators[2].getName().toString());
	}
}
