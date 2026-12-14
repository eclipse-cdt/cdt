/*******************************************************************************
 * Copyright (c) 2004, 2013 IBM Corporation and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     IBM Corporation - initial API and implementation
 *     Bryan Wilkinson (QNX)
 *     Markus Schorn (Wind River Systems)
 *     Jens Elmenthaler - http://bugs.eclipse.org/173458 (camel case completion)
 *******************************************************************************/
package org.eclipse.cdt.core.parser.tests.prefix;

import org.eclipse.cdt.core.dom.ast.IASTCompletionNode;
import org.eclipse.cdt.core.dom.ast.IASTName;
import org.eclipse.cdt.core.dom.ast.IBinding;
import org.eclipse.cdt.core.dom.ast.IFunction;
import org.eclipse.cdt.core.dom.ast.ITypedef;
import org.eclipse.cdt.core.dom.ast.IVariable;

public class BasicCompletionTest extends CompletionTestBase {

	private void testVar(IASTCompletionNode node) throws Exception {
		IASTName[] names = node.getNames();
		assertEquals(1, names.length);
		IBinding[] bindings = names[0].getCompletionContext().findBindings(names[0], true);
		assertEquals(1, bindings.length);
		IVariable var = (IVariable) bindings[0];
		assertEquals("blah", var.getName());
	}

	public void testVar() throws Exception {
		String code = "int blah = 4;" + "int two = bl";

		testVar(getGPPCompletionNode(code));
		testVar(getGCCCompletionNode(code));
	}

	public void testFunction() throws Exception {
		String code = "void func(int x) { }" + "void func2() { fu";

		// C++
		IASTCompletionNode node = getGPPCompletionNode(code);
		IASTName[] names = node.getNames();
		// There are two names, one as an expression, one that isn't connected, one as a declaration
		assertTrue(names.length > 1);
		// The expression points to our functions
		IBinding[] bindings = names[0].getCompletionContext().findBindings(names[0], true);
		// There should be two since they both start with fu
		assertEquals(2, bindings.length);
		assertEquals("func", ((IFunction) bindings[0]).getName());
		assertEquals("func2", ((IFunction) bindings[1]).getName());
		// The other names shouldn't be hooked up
		for (int i = 1; i < names.length; i++) {
			assertNull(names[i].getTranslationUnit());
		}

		// C
		node = getGCCCompletionNode(code);
		names = node.getNames();
		// There are two names, one as an expression, one as a declaration
		assertTrue(names.length > 1);
		// The expression points to our functions
		bindings = sortBindings(names[0].getCompletionContext().findBindings(names[0], true));
		// There should be two since they both start with fu
		assertEquals(2, bindings.length);
		assertEquals("func", ((IFunction) bindings[0]).getName());
		assertEquals("func2", ((IFunction) bindings[1]).getName());
		// The other names shouldn't be hooked up
		for (int i = 1; i < names.length; i++) {
			assertNull(names[i].getTranslationUnit());
		}
	}

	public void testTypedef() throws Exception {
		String code = "void test() {typedef int blah;" + "bl";

		// C++
		IASTCompletionNode node = getGPPCompletionNode(code);
		IASTName[] names = node.getNames();
		assertEquals(2, names.length);
		assertNull(names[1].getTranslationUnit());
		IBinding[] bindings = names[0].getCompletionContext().findBindings(names[0], true);
		assertEquals(1, bindings.length);
		assertEquals("blah", ((ITypedef) bindings[0]).getName());

		// C
		node = getGCCCompletionNode(code);
		names = node.getNames();
		assert (names.length > 0);
		bindings = names[0].getCompletionContext().findBindings(names[0], true);
		assertEquals(1, bindings.length);
		assertEquals("blah", ((ITypedef) bindings[0]).getName());
	}

	public void testBug181624() throws Exception {
		String code = "void foo() {" + "  switch (";

		// C++
		IASTCompletionNode node = getGPPCompletionNode(code);
		assertNotNull(node);

		// C
		node = getGCCCompletionNode(code);
		assertNotNull(node);

		code = "void foo() {" + "  while (";

		// C++
		node = getGPPCompletionNode(code);
		assertNotNull(node);

		// C
		node = getGCCCompletionNode(code);
		assertNotNull(node);
	}

	private static final String testBug267911_data = """
				template <typename T> class CT {};
				template <typename T> class B: public A<T> {
				public:
			       void doit(){}
				};
				int main() {
				   B<int> b;
				   b.
			""";

	public void testBug267911() throws Exception {
		String code = getAboveComment();
		String[] expected = { "B", "doit" };
		checkCompletion(code, true, expected);
	}

	private static final String testBug279931_data = """
				typedef struct MyType {
					int aField;
				} MyType;
			  M
			""";

	public void testBug279931() throws Exception {
		String code = getAboveComment();
		String[] expected = { "MyType", "MyType" };
		checkCompletion(code, true, expected);
		expected = new String[] { "MyType" };
		checkCompletion(code, false, expected);
	}

	private static final String testBug279931a_data = """
				typedef struct MyType {
					int aField;
				} MyType;
			  struct M
			""";

	public void testBug279931a() throws Exception {
		String code = getAboveComment();
		String[] expected = { "MyType" };
		checkCompletion(code, true, expected);
		checkCompletion(code, false, expected);
	}

	private static final String testBug280934_data = """
			 template <t
			""";

	public void testBug280934() throws Exception {
		String code = getAboveComment();
		String[] expected = {};
		checkCompletion(code, true, expected);
	}

	private static final String testBug284245_data = """
				struct s1 {
					struct {
						int a1;
						int a2;
					};
					union {
						int u1;
						char u2;
					};
					int b;
				};
				int test() {
					struct s1 s;
					s.
			""";

	public void testBug284245() throws Exception {
		String code = getAboveComment();
		String[] expectedCpp = { "a1", "a2", "b", "s1", "u1", "u2" };
		String[] expectedC = { "a1", "a2", "b", "u1", "u2" };
		checkCompletion(code, true, expectedCpp);
		checkCompletion(code, false, expectedC);
	}

	private static final String testQualifiedMemberAccess_Bug300139_data = """
				struct A{
					virtual void test() {}
				};
				struct B : A {
					void test() {}
					void func() {
						A::t
			""";

	public void testQualifiedMemberAccess_Bug300139() throws Exception {
		String code = getAboveComment();
		String[] expectedCpp = { "test" };
		checkCompletion(code, true, expectedCpp);
	}

	private static final String testCastExpression_Bug301933_data = """
				typedef int MyType;
				void func(){
				    static_cast<My
			""";

	public void testCastExpression_Bug301933() throws Exception {
		String code = getAboveComment();
		String[] expectedCpp = { "MyType" };
		checkCompletion(code, true, expectedCpp);
	}

	private static final String testConditionalOperator_Bug308611_data = """
				int v1, v2;
				void func() {
			     v1= 0 ? v
			""";

	public void testConditionalOperator_Bug308611() throws Exception {
		String code = getAboveComment();
		String[] expected = { "v1", "v2" };
		checkCompletion(code, true, expected);
		checkCompletion(code, false, expected);
	}

	private static final String testNewExpressions_Bug313982a_data = """
				struct B {
					int m;
				};
				int foo() {
					B * b;
					new (b->
			""";

	public void testNewExpressions_Bug313982a() throws Exception {
		String code = getAboveComment();
		String[] expected = { "B", "m" };
		checkCompletion(code, true, expected);
	}

	private static final String testNewExpressions_Bug313982b_data = """
				struct B {
					int m;
				};
				int foo() {
					B * b;
					new (b->m) B
			""";

	public void testNewExpressions_Bug313982b() throws Exception {
		String code = getAboveComment();
		String[] expected = { "B" };
		checkCompletion(code, true, expected);
	}

	private static final String testNewExpressions_Bug313982c_data = """
				struct B {
					int m;
				};
				int foo() {
					B * b;
					new (b->m) (B
			""";

	public void testNewExpressions_Bug313982c() throws Exception {
		String code = getAboveComment();
		String[] expected = { "B" };
		checkCompletion(code, true, expected);
	}

	private static final String testIncompleteKnrFunction_Bug324384_data = """
				typedef int tint;
				void f(x) ti
			""";

	public void testIncompleteKnrFunction_Bug324384() throws Exception {
		String code = getAboveComment();
		String[] expected = { "tint" };
		checkCompletion(code, false, expected);
	}

	private static final String testIncompleteKnrFunction_Bug324384b_data = """
				void f(x) int y(ti
			""";

	public void testIncompleteKnrFunction_Bug324384b() throws Exception {
		// Content assist won't work here, just verify that we don't run out of memory
		String code = getAboveComment();
		String[] expected = {};
		checkCompletion(code, false, expected);
	}

	private static final String testCompletionInCtorOfMemberInitializer_327064_data = """
				struct A {
					A(int, char, int){}
				};
				struct B :  A {
					B() : A
			""";

	public void testCompletionInCtorOfMemberInitializer_327064() throws Exception {
		String code = getAboveComment();
		String[] expected = { "A" };
		checkNonPrefixCompletion(code, true, expected);
	}

	private static final String testCompletionInCtorOfMemberInitializer_351009_data = """
				struct A {
					A(int, char, int){}
				};
				struct B :  A {
					B();
			  };
			  B::B() : A
			""";

	public void testCompletionInCtorOfMemberInitializer_351009() throws Exception {
		String code = getAboveComment();
		String[] expected = { "A" };
		checkNonPrefixCompletion(code, true, expected);
	}

	private static final String testCompletionInCtorOfVariable_223660_data = """
			 struct S {};
			 void foo() {
			    S b
			""";

	public void testCompletionInCtorOfVariable_223660() throws Exception {
		String code = getAboveComment();
		String[] expected = { "b" };
		checkNonPrefixCompletion(code, true, expected);
	}

	private static final String testCamelCaseCompletion_CScope_data = """
			 typedef int FooBar;
			 typedef int Foo_Bar;
			 FB
			""";

	public void testCamelCaseCompletion_CScope() throws Exception {
		String code = getAboveComment();
		String[] expected = { "FooBar", "Foo_Bar" };
		checkCompletion(code, false, expected);
	}

	private static final String testCamelCaseCompletion_CPPScope_data = """
			 typedef int FooBar;
			 typedef int Foo_Bar;
			 FB
			""";

	public void testCamelCaseCompletion_CPPScope() throws Exception {
		String code = getAboveComment();
		String[] expected = { "FooBar", "Foo_Bar" };
		checkCompletion(code, true, expected);
	}

	private static final String testCamelCaseCompletion_CPPASTQualifiedName_CPPClassScope_data = """
			 class FooBar {
			   FooBar();
			 }
			 FooBar::FB
			""";

	public void testCamelCaseCompletion_CPPASTQualifiedName_CPPClassScope() throws Exception {
		String code = getAboveComment();
		String[] expected = { "FooBar", "FooBar" };
		checkCompletion(code, true, expected);
	}

	private static final String testCamelCaseCompletion_CVisitor_data = """
				struct s1 {
				  int fooBar;
				  int foo_bar;
				};
				void test() {
				  struct s1 s;
				  s.
			""";

	public void testCamelCaseCompletion_CVisitor() throws Exception {
		String code = getAboveComment();
		String[] expected = { "fooBar", "foo_bar" };
		checkCompletion(code, false, expected);
	}

	private static final String testCompletionInSizeof340664_data = """
				void someFunction() {
				    int abc[5];
				    sizeof(ab
			""";

	public void testCompletionInSizeof340664() throws Exception {
		String code = getAboveComment();
		String[] expected = { "abc" };
		checkCompletion(code, false, expected);
		checkCompletion(code, true, expected);
	}

	private static final String testCompletionInParamlistOfCtor_338949_data = """
				typedef int abc;
				struct X {
				  X(ab
			""";

	public void testCompletionInParamlistOfCtor_338949() throws Exception {
		String code = getAboveComment();
		String[] expected = { "abc" };
		checkCompletion(code, false, expected);
		checkCompletion(code, true, expected);
	}

	private static final String testCompletionInDesignatedInitializor_353281a_data = """
			 struct foo { int axx;};
			 struct foo bar = {.a
			""";

	public void testCompletionInDesignatedInitializor_353281a() throws Exception {
		String code = getAboveComment();
		String[] expected = { "axx" };
		checkCompletion(code, false, expected);
	}

	private static final String testCompletionInDesignatedInitializor_353281b_data = """
				struct foo { int axx;};
				void func()
				{
					struct foo bar = {.a
			""";

	public void testCompletionInDesignatedInitializor_353281b() throws Exception {
		String code = getAboveComment();
		String[] expected = { "axx" };
		checkCompletion(code, false, expected);
	}
}
