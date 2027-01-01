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

public abstract class BinaryExpressionTests extends TestBase {
	public static class NonIndexingTests extends BinaryExpressionTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends BinaryExpressionTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testSimpleBooleanValues_data = new String[] { //
			"""
					 constexpr bool f() {
						bool a { true };
						return a && false;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testSimpleBooleanValues() throws Exception {
		assertEvaluationEquals(false);
	}

	private static final String[] testAssignmentReturnsLValue_data = new String[] { //
			"""
					 	constexpr int f() {
					 		int x = 5;
							(x=3)++;
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testAssignmentReturnsLValue() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String[] testBinaryExpressionSequence_data = new String[] { //
			"""
					 constexpr int addTwice(int op1, int op2) {
					   op1 += op2;
					   op1 += op2;
					   return op1;
					 }
					""", //
			"""
					 constexpr int x = addTwice(2, 5);
					""" };

	@Test
	public void testBinaryExpressionSequence() throws Exception {
		assertEvaluationEquals(12);
	}

	private static final String[] testContextualConversionInAnd_506972_data = new String[] { //
			"""
						struct BooleanConvertible {
							bool value;
							constexpr explicit operator bool() const {
								return value;
							}
						};
						constexpr BooleanConvertible variable{true};
					""", //
			"""
						constexpr bool actual = variable && variable;
					""" };

	@Test
	public void testContextualConversionInAnd_506972() throws Exception {
		assertEvaluationEquals(true);
	}

	private static final String[] testContextualConversionInOr_506972_data = new String[] { //
			"""
						struct BooleanConvertible {
							bool value;
							constexpr explicit operator bool() const {
								return value;
							}
						};
						constexpr BooleanConvertible variable{true};
					""", //
			"""
						constexpr bool actual = variable || variable;
					""" };

	@Test
	public void testContextualConversionInOr_506972() throws Exception {
		assertEvaluationEquals(true);
	}
}
