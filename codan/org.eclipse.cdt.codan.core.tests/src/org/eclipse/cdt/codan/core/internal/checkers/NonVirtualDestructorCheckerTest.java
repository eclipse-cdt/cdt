/*******************************************************************************
 * Copyright (c) 2011, 2012 Patrick Hofer and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Patrick Hofer - Initial API and implementation
 *     Tomasz Wesolowski
 *     Sergey Prigogin (Google)
 *******************************************************************************/
package org.eclipse.cdt.codan.core.internal.checkers;

import org.eclipse.cdt.codan.core.tests.CheckerTestCase;
import org.eclipse.cdt.codan.internal.checkers.NonVirtualDestructorChecker;
import org.eclipse.core.resources.IMarker;

/**
 * Test for {@link NonVirtualDestructorChecker} class.
 */
public class NonVirtualDestructorCheckerTest extends CheckerTestCase {
	@Override
	public boolean isCpp() {
		return true;
	}

	@Override
	public void setUp() throws Exception {
		super.setUp();
		enableProblems(NonVirtualDestructorChecker.PROBLEM_ID);
	}

	private static final String testVirtualDtorInClass_data = """
			 struct A {
			   virtual void f() = 0;
			   virtual ~A(); // ok.
			 };
			""";

	public void testVirtualDtorInClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testNonPublicVirtualDtorInClass_data = """
			 struct A {
			   virtual void f() = 0;
			 protected:
			   ~A(); // ok.
			 };
			""";

	public void testNonPublicVirtualDtorInClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testPublicVirtualDtorInClass_data = """
			 struct A {
			   virtual void f() { };
			   ~A(); // warn! public non-virtual dtor.
			 };
			""";

	public void testPublicVirtualDtorInClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(3);
	}

	private static final String testImplicitPublicNonVirtualDtorInClass_data = """
			 struct A {
			   virtual void f() { };
			   // warn! implicit public non-virtual dtor.
			 };
			""";

	public void testImplicitPublicNonVirtualDtorInClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(1);
	}

	private static final String testPublicNonVirtualDtorCanBeCalledFromFriendClass_data = """
			 struct F { };

			 struct A {
			   virtual void f() { };
			 private:
			   friend class F;
			   ~A(); // warn! can be called from class F.
			 };
			""";

	public void testPublicNonVirtualDtorCanBeCalledFromFriendClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(7);
	}

	private static final String testVirtualDtorInBaseClass1_data = """
			 struct A {
			   virtual void f() { };
			   virtual ~A();
			 };

			 struct B {
			   ~B(); // ok.
			 };
			""";

	public void testVirtualDtorInBaseClass1() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testVirtualDtorInBaseClass2_data = """
			 struct A {
			   virtual void f() { };
			   virtual ~A();  // ok.
			 };

			 struct B : public A { };

			 struct C { };

			 struct D : public B, C { };

			 struct E : public D { };
			""";

	public void testVirtualDtorInBaseClass2() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testVirtualDtorInBaseClass3_data = """
				class A {
				public:
				  virtual ~A();
				};

				class B : public A {
				public:
				  ~B();
				  virtual void m();
				  friend class C;
				};
			""";

	public void testVirtualDtorInBaseClass3() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testNonVirtualDtorInBaseClass_data = """
			 struct A {
			   virtual void f() { };
			   ~A();  // warn! public non-virtual dtor.
			          // this affects B, D and E further down in the hierarchy as well
			 };

			 struct B : public A { };

			 struct C { };

			 struct D : public B, C { };

			 struct E : public D {
			 };
			""";

	public void testNonVirtualDtorInBaseClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(3, 7, 11, 13);
	}

	private static final String testAbstractBaseClass_data = """
			 class A {
			   virtual void f1() { };
			   virtual void f2() = 0;
			 };

			 class B : public A {
			   virtual void f1() { };
			   virtual void f2() { };
			   virtual ~B();
			 };
			""";

	public void testAbstractBaseClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		// It doesn't matter if the class is abstract or not - dtor can be called polymorphically.
		checkErrorLines(1);
	}

	private static final String testImplicitDtorInBaseClass_data = """
				struct Base {
				};
				struct Derived : Base {
					virtual void bar();
				};
			""";

	public void testImplicitDtorInBaseClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(3);
	}

	private static final String testExplicitDtorInBaseClass_data = """
				struct Base {
			  	~Base();
				};
				struct Derived : Base {
					virtual void bar();
				};
			""";

	public void testExplicitDtorInBaseClass() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLines(4);
	}

	private static final String testBug368446_stackOverflow_data = """
			 class C : public C {};
			""";

	public void testBug368446_stackOverflow() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testBug368446_stackOverflow_indirect_data = """
			 class B;
			 class A : public B {};
			 class B : public A {};
			""";

	public void testBug368446_stackOverflow_indirect() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testBug372009_wrongClassNameInMessage_data = """
			 class Foo {
			   virtual void bar();
			 };
			""";

	public void testBug372009_wrongClassNameInMessage() throws Exception {
		loadCodeAndRun(getAboveComment());
		assertMessageContains("Foo", markers[0]);
	}

	private static final String testBug496628_MarkerBounds_data = """
				class Foo {
					virtual void bar();
				};
			""";

	public void testBug496628_MarkerBounds() throws Exception {
		String code = getAboveComment();
		loadCodeAndRun(code);
		IMarker marker = checkErrorLine(1);
		int start = marker.getAttribute(IMarker.CHAR_START, -1);
		int end = marker.getAttribute(IMarker.CHAR_END, -1);
		// The error should not cover the entire class
		assertTrue((start == -1 && end == -1) || // ok, not multi-line
				!code.substring(start, end).contains("\n"));
	}

	private static final String testNestedClasses_Bug468749_data = """
			class A {
			public:
				class B {
				public:
					virtual void test();
				};
			}
			""";

	public void testNestedClasses_Bug468749() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLine(3, NonVirtualDestructorChecker.PROBLEM_ID);
	}

	private static final String testDeferredClasses_Bug458850_data = """
			template <typename T>
			class A {
			   virtual void f() {}
			public:
			    virtual ~A() {}
			};
			template <typename T>
			class B : public A<T> {
			    virtual void f() {}
			};
			""";

	public void testDeferredClasses_Bug458850() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testDeferredClasses1_Bug468742_data = """
			template<typename T>
			class Base;
			template <typename T>
			class A {
			    using type = Base<T>;
			};
			template<typename T>
			class B: public A<T>::type {
			  virtual void f() {}
			};
			""";

	public void testDeferredClasses1_Bug468742() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkNoErrors();
	}

	private static final String testDeferredClasses2_Bug468742_data = """
			struct Root {
			};
			template<typename T>
			class A: public T {
			public:
			  virtual int f() const = 0;
			};
			typedef A<Root> B;
			class C: public A<Root> {
			};
			""";

	public void testDeferredClasses2_Bug468742() throws Exception {
		loadCodeAndRun(getAboveComment());
		checkErrorLine(9);
	}
}
