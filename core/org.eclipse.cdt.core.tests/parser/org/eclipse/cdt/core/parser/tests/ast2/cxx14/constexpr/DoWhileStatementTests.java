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

import org.eclipse.cdt.internal.core.dom.parser.IntegralValue;
import org.junit.jupiter.api.Test;

public abstract class DoWhileStatementTests extends TestBase {
	public static class NonIndexingTests extends DoWhileStatementTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends DoWhileStatementTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testDoWhile_data = new String[] { //
			"""
					 constexpr int f(int n) {
					   int sum { 0 };
					   int i { 0 };
					   do {
					     sum += i;
					     i++;
					 	 } while (i <= n);
					   return sum;
					 }
					""", //
			"""
					 constexpr int x = f(10);
					""" };

	@Test
	public void testDoWhile() throws Exception {
		assertEvaluationEquals(55);
	}

	private static final String[] testDoWhileInfiniteLoop_data = new String[] { //
			"""
					 constexpr int f() {
					   int sum { 0 };
					   do {
					     sum++;
					 	 } while (true);
					   return sum;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testDoWhileInfiniteLoop() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testDoWhileReturn_data = new String[] { //
			"""
					 constexpr int f() {
					   int sum { 0 };
					   do {
					     return 42;
					 	 } while (true);
					   return sum;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testDoWhileReturn() throws Exception {
		assertEvaluationEquals(42);
	}

	private static final String[] testDoWhileWithNonCompoundBodyStatement_data = new String[] { //
			"""
						constexpr int f(int n) {
						  int sum { 0 };
						  do
						    --n, ++sum;
						  while(n > 0);
						  return sum;
						}
					""", //
			"""
						constexpr int x = f(10);
					""" };

	@Test
	public void testDoWhileWithNonCompoundBodyStatement() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String[] testDoWhileWithReturnInNonCompoundBodyStatement_data = new String[] { //
			"""
						constexpr int f(int n) {
						  int sum { 0 };
						  do
						    return 42;
						  while(n > 0);
						  return sum;
						}
					""", //
			"""
						constexpr int x = f(10);
					""" };

	@Test
	public void testDoWhileWithReturnInNonCompoundBodyStatement() throws Exception {
		assertEvaluationEquals(42);
	}
}
