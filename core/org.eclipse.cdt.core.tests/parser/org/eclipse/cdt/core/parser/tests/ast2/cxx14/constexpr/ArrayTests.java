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

public abstract class ArrayTests extends TestBase {
	public static class NonIndexingTests extends ArrayTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends ArrayTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testInitializationOfMultiDimensionalArrays_data = new String[] { //
			"""
					 constexpr int f() {
						int foo[3][2] { {1,2}, {2, 3},{ 4, 5} };
						return foo[2][1];
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testInitializationOfMultiDimensionalArrays() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testAssignmentOfArrays_data = new String[] { //
			"""
					 constexpr int f() {
						int foo[3] { 1, 2, 3 };
						foo[1] = foo[0] + foo[2];
					  return foo[1];
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testAssignmentOfArrays() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String[] testAssignmentOfMultiDimensionalArrays_data = new String[] { //
			"""
					 constexpr int f() {
						int foo[3][2] { {1,2}, {2, 3},{ 4, 5} };
						foo[0][1] = 3;
					  return foo[0][1];
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testAssignmentOfMultiDimensionalArrays() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testGlobalArrayAccessValue_data = new String[] { //
			"""
						constexpr int a[2][2] { { 1, 2 }, { 3, 4 } };
						constexpr int f() {
							return a[0][0];
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testGlobalArrayAccessValue() throws Exception {
		assertEvaluationEquals(1);
	}

	private static final String[] testReferenceToArrayCell_data = new String[] { //
			"""
					 constexpr int f() {
					  int x[2][2] { { 1, 2 }, { 3, 4 } };
					  int &xref { x[1][1] };
					  int &xref2 { x[1][1] };
					  xref++;
					  xref = xref * xref2;
					  return x[1][1];
					 }
					""", //
			"""
					 constexpr auto x = f();
					""" };

	@Test
	public void testReferenceToArrayCell() throws Exception {
		assertEvaluationEquals(25);
	}

	private static final String[] testPointerDereferencingOnArrayName_data = new String[] { //
			"""
						constexpr int f() {
							int bar[2] { 3, 7 };
							(*bar)++;
							return bar[0];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerDereferencingOnArrayName() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String[] testPointerToArrayReturnedFromMemberFunction1_data = new String[] { //
			"""
						class S {
							int arr[4];
						public:
							constexpr S():arr{5,6,7,8} {}
							constexpr int *getPtr() {
								return arr;
							}
						};
						constexpr int f() {
							S s{};
							int *ptr = s.getPtr();
							return *ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerToArrayReturnedFromMemberFunction1() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testPointerToArrayReturnedFromMemberFunction2_data = new String[] { //
			"""
						class S {
							int arr[4];
						public:
							constexpr S():arr{5,7,9,11} {}
							constexpr int *getPtr() {
								return arr;
							}
						};
						constexpr int f() {
							S s{};
							int *ptr = s.getPtr();
							ptr += 2;
							return *ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerToArrayReturnedFromMemberFunction2() throws Exception {
		assertEvaluationEquals(9);
	}

	private static final String[] testPointerToArrayReturnedFromMemberFunction3_data = new String[] { //
			"""
						class S {
							int arr[4];
						public:
						  constexpr S():arr{5,7,9,11} {}
						  constexpr int *getBegin() {
						    return arr;
						  }
						  constexpr int *getEnd() {
						    return arr + 4;
						  }
						};

						constexpr int f() {
						  S s{};
						  int *begin = s.getBegin();
						  int *end = s.getEnd();
						  int sum = 0;
						  for(; begin != end; begin++) {
						    sum += *begin;
						  }
						  return sum;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerToArrayReturnedFromMemberFunction3() throws Exception {
		assertEvaluationEquals(32);
	}

	private static final String[] testReferenceToArray1_data = new String[] { //
			"""
						constexpr int f() {
							int arr[] = {1, 2, 3};
							int (&arrRef)[3] = arr;
							return arrRef[2];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testReferenceToArray1() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testReferenceToArray2_data = new String[] { //
			"""
						constexpr int f() {
							int arr[] = {1, 2, 3};
							int (&arrRef)[3] = arr;
							arrRef[2] *= 2;
							return arr[2];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testReferenceToArray2() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testReferenceToArray3_data = new String[] { //
			"""
						constexpr int f() {
							int arr[] = {1, 2, 3};
							int (&arrRef)[3] = arr;
							for(int& i : arrRef) {
								i *= 2;
							}
							return arr[2];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testReferenceToArray3() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testPointerArithmeticsOnMultidimensionalArray_data = new String[] { //
			"""
						constexpr int f() {
							int bar[2][2] { { 3, 5 }, {7, 11 } };
							int * bar_ptr { bar[1] };
							(*bar_ptr)++;
							return *bar_ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPointerArithmeticsOnMultidimensionalArray() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String[] testPassArrayToFunctionAsPointerAndModifyCell_data = new String[] { //
			"""
						constexpr void g(int * array) {
							array[0] = 1337;
						}
						constexpr int f() {
							int bar[2] { 1, 2 };
							g(bar);
							return bar[0];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPassArrayToFunctionAsPointerAndModifyCell() throws Exception {
		assertEvaluationEquals(1337);
	}

	private static final String[] testPassMultiDimensionalArrayToFunctionAsPointerAndModifyCell_data = new String[] { //
			"""
						constexpr void g(int array[2][2]) {
							array[1][0] = 1337;
						}
						constexpr int f() {
							int bar[2][2] { { 3, 5 }, { 7, 11 } };
							g(bar);
							return bar[1][0];
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPassMultiDimensionalArrayToFunctionAsPointerAndModifyCell() throws Exception {
		assertEvaluationEquals(1337);
	}

	private static final String[] testInitializationOfArrays_data = new String[] { //
			"""
					 constexpr int f() {
						int foo[] { 1, 2, 3, 4, 5 };
						return foo[2];
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testInitializationOfArrays() throws Exception {
		assertEvaluationEquals(3);
	}
}
