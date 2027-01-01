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

public abstract class UnaryExpressionTests extends TestBase {
	public static class NonIndexingTests extends UnaryExpressionTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends UnaryExpressionTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testSimpleSequence_data = new String[] { //
			"""
					 constexpr int doubleIncrement(int n) {
					   ++n;
					   ++n;
					   return n;
					 }
					""", //
			"""
					 constexpr int x = doubleIncrement(0);
					""" };

	@Test
	public void testSimpleSequence() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testAssignmentWithPostfixIncrSideEffects_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   int m { n++ };
					   int o { n++ };
					   return n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testAssignmentWithPostfixIncrSideEffects() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testAssignmentWithPostfixDecrSideEffects_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   int m { n-- };
					   int o { n-- };
					   return n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testAssignmentWithPostfixDecrSideEffects() throws Exception {
		assertEvaluationEquals(-2);
	}

	private static final String[] testAssignmentWithPrefixDecrSideEffects_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   int m { --n };
					   int o { --n };
					   return n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testAssignmentWithPrefixDecrSideEffects() throws Exception {
		assertEvaluationEquals(-2);
	}

	private static final String[] testAssignmentWithPrefixIncrSideEffects_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   int m { ++n };
					   int o { ++n };
					   return n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testAssignmentWithPrefixIncrSideEffects() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testPostfixIncrSemantics_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   return n++;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testPostfixIncrSemantics() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testPostfixDecrSemantics_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   return n++;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testPostfixDecrSemantics() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testPrefixIncrSemantics_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   return ++n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testPrefixIncrSemantics() throws Exception {
		assertEvaluationEquals(1);
	}

	private static final String[] testPrefixDecrSemantics_data = new String[] { //
			"""
					 constexpr int function() {
					   int n { 0 };
					   return --n;
					 }
					""", //
			"""
					 constexpr int x = function();
					""" };

	@Test
	public void testPrefixDecrSemantics() throws Exception {
		assertEvaluationEquals(-1);
	}

	private static final String[] testPrefixIncrementReturnsLvalue_data = new String[] { //
			"""
						constexpr int f() {
						  int x = 2;
						  ++(++x);
						  return x;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPrefixIncrementReturnsLvalue() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String[] testContextualConversionInNot_506972_data = new String[] { //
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
						constexpr bool actual = !variable;
					""" };

	@Test
	public void testContextualConversionInNot_506972() throws Exception {
		assertEvaluationEquals(false);
	}
}
