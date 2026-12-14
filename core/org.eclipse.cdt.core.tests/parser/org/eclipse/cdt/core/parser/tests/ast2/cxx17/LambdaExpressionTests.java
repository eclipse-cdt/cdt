/*******************************************************************************
 * Copyright (c) 2018 Institute for Software, HSR Hochschule fuer Technik
 * Rapperswil, University of applied sciences and others
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Hansruedi Patzen (IFS)
 *******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.cxx17;

import org.eclipse.cdt.core.parser.tests.ast2.AST2CPPTestBase;
import org.junit.jupiter.api.Test;

/**
 * AST tests for C++17 lambda changes.
 */
public class LambdaExpressionTests extends AST2CPPTestBase {
	private static final String testLambdaCaptures_535196_1_data = """
			 struct S {
			 	void foo() {
			 		[*this] { }();
			 	}
			 };
			""";

	@Test
	public void testLambdaCaptures_535196_1() throws Exception {
		parseAndCheckBindings();
	}

	private static final String testLambdaCaptures_535196_2_data = """
			 struct S {
			 	void bar() {
			 	}
			 	void foo() {
			 		[*this] { bar(); }();
			 	}
			 };
			""";

	@Test
	public void testLambdaCaptures_535196_2() throws Exception {
		parseAndCheckBindings();
	}

	private static final String testLambdaCaptures_535196_3_data = """
			 struct S {
			 	void bar(int k) {
			 	}
			 	void foo() {
			 		[m = 3, *this] { bar(m); }();
			 	}
			 };
			""";

	@Test
	public void testLambdaCaptures_535196_3() throws Exception {
		parseAndCheckBindings();
	}

	private static final String testLambdaConstexpr_560483_data = """
			int main() {
				auto f = []() constexpr {return 2;};
				return 0;
			}
			""";

	@Test
	public void testLambdaConstexpr_560483() throws Exception {
		parseAndCheckBindings();
	}
}
