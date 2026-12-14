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
*******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.cxx14.constexpr;

import org.junit.jupiter.api.Test;

public abstract class StructuredBindingTests extends TestBase {
	public static class NonIndexingTests extends StructuredBindingTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends StructuredBindingTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testBindingFirstElementOfArray_data = new String[] { //
			"""
						constexpr int f() {
							int arr[]{8, 9};
							auto [first, second] = arr;
							return first;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testBindingFirstElementOfArray() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String[] testBindingSecondElementOfArray_data = new String[] { //
			"""
						constexpr int f() {
							int arr[]{8, 9};
							auto [first, second] = arr;
							return second;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testBindingSecondElementOfArray() throws Exception {
		assertEvaluationEquals(9);
	}

	private static final String[] testBindingOutOfBoundElementOfArray_data = new String[] { //
			"""
						constexpr int f() {
							int arr[]{8, 9};
							auto [first, second, third] = arr;
							return third;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testBindingOutOfBoundElementOfArray() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingFirstMemberOfObject_data = new String[] { //
			"""
						struct Pair {
							int i;
							double d;
						} p{42, 5.0};
						constexpr auto f() {
							auto [first, second] = p;
							return first;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testBindingFirstMemberOfObject() throws Exception {
		assertEvaluationEquals(42);
	}

	private static final String[] testBindingSecondMemberOfObject_data = new String[] { //
			"""
						struct Pair {
							int i;
							double d;
						} p{42, 5.0};
						constexpr auto f() {
							auto [first, second] = p;
							return second;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testBindingSecondMemberOfObject() throws Exception {
		assertEvaluationEquals(5.0);
	}

	private static final String[] testBindingInheritedMember_data = new String[] { //
			"""
						struct Base {
							int i;
						};
						struct Sub : Base {
						} s{5};
						auto [inherited] = s;
					""", //
			"""
						auto x = inherited;
					""" };

	@Test
	public void testBindingInheritedMember() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testBindingOutOfBoundElementOfObject_data = new String[] { //
			"""
						struct Mono {
							int i;
						} p{42};
						constexpr auto f() {
							auto [first, second] = p;
							return second;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testBindingOutOfBoundElementOfObject() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testUninitializedStructuredBinding_data = new String[] { //
			"""
						constexpr auto f() {
							auto [first, second];
							return second;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testUninitializedStructuredBinding() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeObjectWithMemberGet_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr static size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return t;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeObjectWithMemberGet() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testBindingOutOfTupleLikeObjectWithFreeGet_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr static size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						template <size_t I, typename T, size_t N>
						constexpr auto get(std::array<T, N> const & values) {
							return values.elements[I];
						}
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return t;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeObjectWithFreeGet() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testBindingOutOfTupleLikeObjectWithTooFewElements_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr static size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 2> values{{1, 2}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return t;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeObjectWithTooFewElements() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeObjectWithTooManyElements_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr static size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s] = createValues();
							return f;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeObjectWithTooManyElements() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeValueMemberIsStaticConst_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							static const size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return s;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeValueMemberIsStaticConst() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String[] testBindingOutOfTupleLikeValueMemberIsNonConstexpr_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							static size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return f;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeValueMemberIsNonConstexpr() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeValueMemberIsNonStatic_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr size_t value = N;
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return f;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeValueMemberIsNonStatic() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeValueMemberIsNonIntegral_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							constexpr static double value = static_cast<double>(N);
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return f;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeValueMemberIsNonIntegral() throws Exception {
		assertEvaluationProblem();
	}

	private static final String[] testBindingOutOfTupleLikeValueMemberWithNonConstexprInitialization_data = new String[] { //
			"""
						namespace std {
						using size_t = unsigned long long;
						template <typename T, size_t N>
						struct array {
							T elements[N];
							template <size_t I>
							constexpr auto get() {
								return elements[I];
							}
						};
						size_t nonConstexprFunction() {
							return 3;
						}
						template <typename T>
						struct tuple_size;
						template <typename T, size_t N>
						struct tuple_size<array<T, N>> {
							static const size_t value = nonConstexprFunction();
						};
						template <size_t I, typename T>
						struct tuple_element;
						template <size_t I, typename T, size_t N>
						struct tuple_element<I, array<T, N>> {
							using type = T;
						};
						}
						constexpr auto createValues() {
							std::array<int, 3> values{{1, 2, 3}};
							return values;
						}
						constexpr auto foo() {
							auto [f, s, t] = createValues();
							return s;
						}
					""", //
			"""
						constexpr auto x = foo();
					""" };

	@Test
	public void testBindingOutOfTupleLikeValueMemberWithNonConstexprInitialization() throws Exception {
		assertEvaluationProblem();
	}
}
