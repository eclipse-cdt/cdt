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

public abstract class ClassTemplateTests extends TestBase {
	public static class NonIndexingTests extends ClassTemplateTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends ClassTemplateTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testInstantiationOfClassTemplate_data = new String[] { //
			"""
						template<typename T>
						struct Point {
							T x;
							T y;
							constexpr T len() {
								return x * x + y * y;
							}
						};
						constexpr int f() {
							Point<int> a{3,4}	;
							return a.len();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testInstantiationOfClassTemplate() throws Exception {
		assertEvaluationEquals(25);
	}

	private static final String[] testInstantiationOfClassTemplateWithNontypeTemplateParameter1_data = new String[] { //
			"""
						template<int X>
						struct Multiplier {
							int y;
							constexpr int product() {
								return X * y;
							}
						};
						constexpr int f() {
							Multiplier<5> m{7};
							return m.product();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testInstantiationOfClassTemplateWithNontypeTemplateParameter1() throws Exception {
		assertEvaluationEquals(35);
	}

	private static final String[] testInstantiationOfClassTemplateWithNontypeTemplateParameter2_data = new String[] { //
			"""
						template<int X, int Y>
						struct Multiplier {
							int x = X;
							int y = Y;
							constexpr int product() {
								return x * y;
							}
						};
						constexpr int f() {
							Multiplier<5, 7> m{};
							return m.product();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testInstantiationOfClassTemplateWithNontypeTemplateParameter2() throws Exception {
		assertEvaluationEquals(35);
	}

	private static final String[] testAliasTemplate1_data = new String[] { //
			"""
						template<int X, int Y>
						struct Adder {
							constexpr int sum() {
								return X + Y;
							}
						};

						template<int Y>
						using FiveAdder = Adder<5, Y>;

						constexpr int f() {
							FiveAdder<12> adder{};
							return adder.sum();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testAliasTemplate1() throws Exception {
		assertEvaluationEquals(17);
	}

	private static final String[] testInstantiationOfBaseClassTemplate1_data = new String[] { //
			"""
						template<int T>
						struct X {
							constexpr int get() const {
								return T;
							}
						};
						template<int T>
						struct S : X<2*T> {
						};
						constexpr int f() {
							S<5> s{};
							return s.get();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testInstantiationOfBaseClassTemplate1() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String testInstantiationOfBaseClassTemplate2_data = """
				template<int T>
				struct X {
					int x = 2*T;
				};
				template<int T>
				struct S : X<T> {
					constexpr int get() const {
						return 3 * this->x;
					}
				};
				constexpr int f() {
					S<5> s{};
					return s.get();
				}
				constexpr int x = f();
			""";

	@Test
	public void testInstantiationOfBaseClassTemplate2() throws Exception {
		assertEvaluationEquals(30);
	}

	private static final String[] testTemplateArgumentInMemberInitializerList_data = new String[] { //
			"""
						template<int I>
						struct S {
							constexpr S():x{I*2} {}
							int x;
						};

						constexpr int f() {
							S<5> s{};
							return s.x;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testTemplateArgumentInMemberInitializerList() throws Exception {
		assertEvaluationEquals(10);
	}
}
