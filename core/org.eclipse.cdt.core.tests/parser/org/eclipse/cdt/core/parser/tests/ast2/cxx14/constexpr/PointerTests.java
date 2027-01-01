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

public abstract class PointerTests extends TestBase {
	public static class NonIndexingTests extends PointerTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends PointerTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testPointerArithmeticsPostFixIncr_data = new String[] { //
			"""
					 constexpr int f() {
					  int bar[2] { 3, 7 };
					  int * bar_ptr { bar };
					  bar_ptr++;
					 	return *bar_ptr;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testPointerArithmeticsPostFixIncr() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testPointerArithmeticsPostFixDecr_data = new String[] { //
			"""
					 constexpr int f() {
					  int bar[2] { 3, 7 };
					  int * bar_ptr { bar };
					  bar_ptr++;
					  bar_ptr--;
					 	return *bar_ptr;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testPointerArithmeticsPostFixDecr() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testDereferencingOfPointerToInvalidMemoryShouldFail_data = new String[] { //
			"""
						constexpr int f() {
							int n { 0 };
							int * nPtr { &n };
							nPtr++;
							return *nPtr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testDereferencingOfPointerToInvalidMemoryShouldFail() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerArithmeticInDeclaration_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 2 };
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerArithmeticInDeclaration() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testSubtractionOfPointersToSameArrayShouldYieldDistance_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							int * bar_ptr2 { bar + 3 };
							return bar_ptr2 - bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSubtractionOfPointersToSameArrayShouldYieldDistance() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointerAddition_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							bar_ptr = bar_ptr + 1;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerAddition() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testPointerAdditionAndAssignment_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							bar_ptr += 2;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerAdditionAndAssignment() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testPointerSubtraction_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 2};
							bar_ptr = bar_ptr - 2;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerSubtraction() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointerSubtractionAndAssignment_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 2 };
							bar_ptr -= 2;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerSubtractionAndAssignment() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointerDeclarationFromPointer_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							int * bar_ptr2 { bar_ptr };
							return *bar_ptr2;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDeclarationFromPointer() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointersHaveSeparatePositions_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							int * bar_ptr2 { bar_ptr };
							bar_ptr++;
							return *bar_ptr2;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointersHaveSeparatePositions() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointerAdditionInDeclaration_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							int * bar_ptr2 { bar_ptr + 1 };
							return *bar_ptr2;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerAdditionInDeclaration() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testPointerSubtractionInDeclaration_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 3 };
							int * bar_ptr2 { bar_ptr - 1 };
							return *bar_ptr2;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerSubtractionInDeclaration() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testDereferencingOnePastTheEndPointerIsInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 3 };
							bar_ptr++;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testDereferencingOnePastTheEndPointerIsInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testDereferencingIncrementedOnePastTheEndAndThenDecrementedBackInRageAgainPointerIsValid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 3 };
							bar_ptr++;
							bar_ptr--;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testDereferencingIncrementedOnePastTheEndAndThenDecrementedBackInRageAgainPointerIsValid()
			throws Exception {
		assertEvaluationEquals(11);
	}

	private static final String[] testDereferencingIncrementedTWOPastTheEndAndThenDecrementedBackInRageAgainPointerIsInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 3 };
							bar_ptr += 2;
							bar_ptr -= 2;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testDereferencingIncrementedTWOPastTheEndAndThenDecrementedBackInRageAgainPointerIsInvalid()
			throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerWithNegativePositionIsInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							bar_ptr--;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerWithNegativePositionIsInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerThatOnceHasNegativePositionStaysInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar };
							bar_ptr--;
							bar_ptr++;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerThatOnceHasNegativePositionStaysInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerDeclaredOnePastTheEndIsInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 4 };
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDeclaredOnePastTheEndIsInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerDeclaredOnePastTheEndAndThenDecrementedBackInRageAgainIsValid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 4 };
							bar_ptr--;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDeclaredOnePastTheEndAndThenDecrementedBackInRageAgainIsValid() throws Exception {
		assertEvaluationEquals(11);
	}

	private static final String[] testPointerDeclaredTwoPastTheEndAndThenDecrementedBackInRageAgainStaysInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar + 5 };
							bar_ptr -= 2;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDeclaredTwoPastTheEndAndThenDecrementedBackInRageAgainStaysInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerDeclaredWithNegativePositionIsInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar - 1 };
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDeclaredWithNegativePositionIsInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerDelcaredWithNegativePositionStaysInvalid_data = new String[] { //
			"""
						constexpr int f() {
							int bar[4] { 3, 5, 7, 11 };
							int * bar_ptr { bar - 1 };
							bar_ptr++;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDelcaredWithNegativePositionStaysInvalid() throws Exception {
		assertEvaluationEquals(IntegralValue.ERROR);
	}

	private static final String[] testPointerAssignment_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };   // declaration
					      int b { 2 };
							int * ptr { &a };
					      ptr = &b;
							return *ptr;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testPointerAssignment() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testPointerValueAssignment_data = new String[] { //
			"""
						constexpr auto f() {
							int x { 1 };
							int * x_ptr { &x };
							*x_ptr = 2;
							return *x_ptr;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testPointerValueAssignment() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testPointerToStructMember_data = new String[] { //
			"""
						struct S {
							int x, y;
						};
						constexpr int f() {
							S s { 1, 2 };
							int * s_ptr { &s.x };
							*s_ptr = 3;
							return *s_ptr;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testPointerToStructMember() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testPointer_data = new String[] { //
			"""
						constexpr int f() {
							int a { 5 };
							int * aPtr { &a };
							(*aPtr)++;
							return a;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testPointer() throws Exception {
		assertEvaluationEquals(6);
	}
}
