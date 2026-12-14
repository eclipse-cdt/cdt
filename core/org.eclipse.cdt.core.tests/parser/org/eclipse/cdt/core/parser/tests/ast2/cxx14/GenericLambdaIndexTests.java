/*******************************************************************************
 * Copyright (c) 2017 Nathan Ridge.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.cxx14;

import static org.junit.jupiter.api.Assertions.assertSame;

import org.eclipse.cdt.core.dom.ast.IFunction;
import org.eclipse.cdt.core.parser.tests.ast2.CommonCPPTypes;
import org.eclipse.cdt.internal.index.tests.IndexBindingResolutionTestBase;
import org.junit.jupiter.api.Test;

/**
 * Index tests for C++14 generic lambdas.
 */
public class GenericLambdaIndexTests extends IndexBindingResolutionTestBase {
	public GenericLambdaIndexTests() {
		setStrategy(new SinglePDOMTestStrategy(true));
	}

	private static final String[] testBasicCall_data = new String[] { //
			"""
						auto Identity = [](auto a){ return a; };
					""", //
			"""
						auto three = Identity(3);
						auto hello = Identity("hello");
					""" };

	@Test
	public void testBasicCall() throws Exception {
		BindingAssertionHelper helper = getAssertionHelper();
		helper.assertVariableType("three", CommonCPPTypes.int_);
		helper.assertVariableType("hello", CommonCPPTypes.pointerToConstChar);
	}

	private static final String[] testConversionToFunctionPointer_data = new String[] { //
			"""
						// Adapted from the example in [expr.prim.lambda] p7 in the standard.
						auto Identity = [](auto a){ return a; };
					""", //
			"""
						void f1(int(*)(int));
						void f2(char(*)(int));
						void g(int(*)(int));
						void g(char(*)(char));
						void h(int(*)(int));   // #1
						void h(char(*)(int));  // #2
						int main() {
							f1(Identity);  // ok
							f2(Identity);  // error: not convertible
							g(Identity);   // error: ambiguous
							h(Identity);   // ok: calls #1
						}
					""" };

	@Test
	public void testConversionToFunctionPointer() throws Exception {
		BindingAssertionHelper helper = getAssertionHelper();
		helper.assertNonProblem("f1(Id", "f1");
		helper.assertProblem("f2(Id", "f2");
		helper.assertProblem("g(Id", "g");
		IFunction h1 = helper.assertNonProblem("h(int", "h");
		IFunction hCall = helper.assertNonProblem("h(Id", "h");
		assertSame(h1, hCall);
	}

	private static final String[] testVariadicAutoParameter_data = new String[] { //
			"""
						template <typename... T>
						struct tuple {};

						template <typename... T>
						tuple<T...> make_tuple(T...);

						auto L = [](auto... args) { return make_tuple(args...); };

						struct Cat { void meow(); };

						Cat foo(tuple<int, char>);
						Cat bar(tuple<int, char, float>);

						void waldo(Cat);
					""", //
			"""
						int main() {
						    waldo(foo(L(42, 'x')));
						    waldo(bar(L(42, 'x', 42.0f)));
						}
					""" };

	@Test
	public void testVariadicAutoParameter() throws Exception {
		checkBindings();
	}

	private static final String[] testNestedGenericLambdas_data = new String[] { //
			"""
						// Adapted from the example in [expr.prim.lambda] p6 in the standard.
						namespace std {
							struct ostream {
								template <typename T>
								ostream& operator<<(const T&);
							};
							ostream cout;
						}
						auto vglambda = [](auto printer) {
							return [=](auto&&... ts) {
								return [=]() {
									return printer(ts...);
								};
							};
						};
						auto p = vglambda(
							[](auto v1, auto v2, auto v3) {
								return std::cout << v1 << v2 << v3;
							});
						auto q = p(1, 'a', 3.14);
						void waldo(const std::ostream&);
					""", //
			"""
						int main() {
							waldo(q());
						}
					""" };

	@Test
	public void testNestedGenericLambdas() throws Exception {
		checkBindings();
	}

}
