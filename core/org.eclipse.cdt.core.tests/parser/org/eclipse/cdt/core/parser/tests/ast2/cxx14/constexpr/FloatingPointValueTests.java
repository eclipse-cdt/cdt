/*******************************************************************************
* Copyright (c) 2016 Institute for Software, HSR Hochschule fuer Technik
* Rapperswil, University of applied sciences and others
*
* This program and the accompanying materials
* are made available under the terms of the Eclipse Public License 2.0
* which accompanies this distribution, and is available at
* https://www.eclipse.org/legal/epl-2.0/
*
* SPDX-License-Identifier: EPL-2.0
*******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.cxx14.constexpr;

import org.junit.jupiter.api.Test;

public abstract class FloatingPointValueTests extends TestBase {
	public static class NonIndexingTests extends FloatingPointValueTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}

	}

	public static class SingleProjectTests extends FloatingPointValueTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String testDoubleLiteral_data = """
			 	constexpr auto x = 2.5;
			""";

	@Test
	public void testDoubleLiteral() throws Exception {
		assertEvaluationEquals(2.5);
	}

	private static final String testNegativeDoubleLiteral_data = """
				constexpr auto x = -2.5;
			""";

	@Test
	public void testNegativeDoubleLiteral() throws Exception {
		assertEvaluationEquals(-2.5);
	}

	private static final String testFloatLiteral_data = """
			  constexpr auto x = .5f;
			""";

	@Test
	public void testFloatLiteral() throws Exception {
		assertEvaluationEquals(0.5);
	}

	private static final String testLongDoubleLiteral_data = """
				constexpr auto x = 2.l;
			""";

	@Test
	public void testLongDoubleLiteral() throws Exception {
		assertEvaluationEquals(2.0);
	}

	private static final String testDoubleLiteralWithScientificNotation_data = """
				constexpr auto x = 123.456e-67;
			""";

	@Test
	public void testDoubleLiteralWithScientificNotation() throws Exception {
		assertEvaluationEquals(123.456e-67);
	}

	private static final String testFloatLiteralWithScientificNotation_data = """
				constexpr auto x = .1E4f;
			""";

	@Test
	public void testFloatLiteralWithScientificNotation() throws Exception {
		assertEvaluationEquals(.1E4f);
	}

	private static final String[] testBinaryOperationsWithFloatingPointNumbers_data = new String[] { //
			"""
						constexpr double f() {
						  double x = 5.5;
						  double y = 2.1;
						  return x * 4 + y / 3;
						}
					""", //
			"""
						constexpr double x = f();
					""" };

	@Test
	public void testBinaryOperationsWithFloatingPointNumbers() throws Exception {
		assertEvaluationEquals(22.7);
	}

	private static final String[] testComparisonBetweenFloatingPointValueAndIntegralValue1_data = new String[] { //
			"""
						constexpr bool f() {
						  double x = 5.0;
						  int y = 5;
						  return x == y;
						}
					""", //
			"""
						constexpr bool x = f();
					""" };

	@Test
	public void testComparisonBetweenFloatingPointValueAndIntegralValue1() throws Exception {
		assertEvaluationEquals(true);
	}

	private static final String[] testComparisonBetweenFloatingPointValueAndIntegralValue2_data = new String[] { //
			"""
						constexpr bool f() {
						  double x = 5.1;
						  int y = 5;
						  return x == y;
						}
					""", //
			"""
						constexpr bool x = f();
					""" };

	@Test
	public void testComparisonBetweenFloatingPointValueAndIntegralValue2() throws Exception {
		assertEvaluationEquals(false);
	}

	private static final String testFloatDefaultValue_data = """
				constexpr auto x = float{} + float();
			""";

	@Test
	public void testFloatDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testFloatValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							float x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testFloatValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testDoubleDefaultValue_data = """
				constexpr auto x = double{} + double();
			""";

	@Test
	public void testDoubleDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testDoubleValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							double x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testDoubleValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}
}
