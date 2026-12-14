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

public abstract class ReferenceTests extends TestBase {
	public static class NonIndexingTests extends ReferenceTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends ReferenceTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testSideEffectsOnReferences_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };
							int &aRef { a };
							aRef++;
							return a;
						}
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testSideEffectsOnReferences() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testAssignmentsOnReferences_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };
							int &aRef { a };
							aRef = aRef + 1;
							return a;
						}
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testAssignmentsOnReferences() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testSideEffectsOnNestedReferences_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };
							int &aRef { a };
							int &aRefRef { aRef };
							aRefRef++;
							return a;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testSideEffectsOnNestedReferences() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testAssignmentOnNestedReferences_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };
							int &aRef { a };
							int &aRefRef { aRef };
							aRefRef = aRef + aRefRef;
							return a;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testAssignmentOnNestedReferences() throws Exception {
		assertEvaluationEquals(2);
	}
}
