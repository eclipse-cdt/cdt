/*******************************************************************************
 * Copyright (c) 2006, 2023 Wind River Systems, Inc. and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Markus Schorn - initial API and implementation
 *     Andrew Ferguson (Symbian)
 *     Sergey Prigogin (Google)
 *******************************************************************************/
package org.eclipse.cdt.internal.index.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.regex.Pattern;

import org.eclipse.cdt.core.dom.ast.ASTTypeUtil;
import org.eclipse.cdt.core.dom.ast.DOMException;
import org.eclipse.cdt.core.dom.ast.IASTImplicitName;
import org.eclipse.cdt.core.dom.ast.IASTName;
import org.eclipse.cdt.core.dom.ast.IASTTranslationUnit;
import org.eclipse.cdt.core.dom.ast.IBinding;
import org.eclipse.cdt.core.dom.ast.ICompositeType;
import org.eclipse.cdt.core.dom.ast.IEnumeration;
import org.eclipse.cdt.core.dom.ast.IField;
import org.eclipse.cdt.core.dom.ast.IFunction;
import org.eclipse.cdt.core.dom.ast.IParameter;
import org.eclipse.cdt.core.dom.ast.IPointerType;
import org.eclipse.cdt.core.dom.ast.IScope;
import org.eclipse.cdt.core.dom.ast.ISemanticProblem;
import org.eclipse.cdt.core.dom.ast.IType;
import org.eclipse.cdt.core.dom.ast.ITypedef;
import org.eclipse.cdt.core.dom.ast.IVariable;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPBase;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPClassScope;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPClassSpecialization;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPClassTemplate;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPClassType;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPField;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPFunction;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPFunctionType;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPMethod;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPNamespace;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPNamespaceScope;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPPointerToMemberType;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPSpecialization;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPTemplateArgument;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPTemplateDefinition;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPTemplateInstance;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPTemplateParameter;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPTemplateParameterMap;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPVariable;
import org.eclipse.cdt.core.index.IIndex;
import org.eclipse.cdt.core.index.IIndexBinding;
import org.eclipse.cdt.core.index.IIndexMacro;
import org.eclipse.cdt.core.index.IndexFilter;
import org.eclipse.cdt.core.model.IBuffer;
import org.eclipse.cdt.core.model.ITranslationUnit;
import org.eclipse.cdt.core.model.IWorkingCopy;
import org.eclipse.cdt.internal.core.dom.parser.cpp.CPPTemplateTypeArgument;
import org.eclipse.cdt.internal.core.dom.parser.cpp.ClassTypeHelper;
import org.eclipse.cdt.internal.core.dom.parser.cpp.ICPPInstanceCache;
import org.junit.jupiter.api.Test;

/**
 * For testing PDOM binding resolution
 */
public abstract class IndexCPPBindingResolutionBugsTest extends IndexBindingResolutionTestBase {

	public static class SingleProjectTest extends IndexCPPBindingResolutionBugsTest {
		public SingleProjectTest() {
			setStrategy(new SinglePDOMTestStrategy(true));
		}
	}

	public static class ProjectWithDepProjTest extends IndexCPPBindingResolutionBugsTest {
		public ProjectWithDepProjTest() {
			setStrategy(new ReferencedProject(true));
		}
	}

	public IndexCPPBindingResolutionBugsTest() {
		setStrategy(new SinglePDOMTestStrategy(true));
	}

	private static final String[] test_208558_data = new String[] { //
			"""
					 #define OBJ void foo()
					 #define FUNC() void bar()
					 #define FUNC2(A) void baz()
					""", //
			"""
					 OBJ {}
					 FUNC() {}
					 FUNC2(1) {}
					""" };

	@Test
	public void test_208558() throws Exception {
		IIndex index = getIndex();

		IIndexMacro[] macrosA = index.findMacros("OBJ".toCharArray(), IndexFilter.ALL, npm());
		IIndexMacro[] macrosB = index.findMacros("FUNC".toCharArray(), IndexFilter.ALL, npm());
		IIndexMacro[] macrosC = index.findMacros("FUNC2".toCharArray(), IndexFilter.ALL, npm());

		assertEquals(1, macrosA.length);
		assertEquals(1, macrosB.length);
		assertEquals(1, macrosC.length);
		IIndexMacro obj = macrosA[0];
		IIndexMacro func = macrosB[0];
		IIndexMacro func2 = macrosC[0];

		assertEquals("OBJ", new String(obj.getName()));
		assertEquals("FUNC", new String(func.getName()));
		assertEquals("FUNC2", new String(func2.getName()));

		assertEquals("void foo()", new String(obj.getExpansionImage()));
		assertEquals("void bar()", new String(func.getExpansionImage()));
		assertEquals("void baz()", new String(func2.getExpansionImage()));

		assertEquals("OBJ", new String(obj.getName()));
		assertNull(obj.getParameterList());

		assertEquals("FUNC", new String(func.getName()));
		assertEquals(0, func.getParameterList().length);

		assertEquals("FUNC2", new String(func2.getName()));
		assertEquals(1, func2.getParameterList().length);
		assertEquals("A", new String(func2.getParameterList()[0]));

		IIndexBinding[] bindings = index.findBindings(Pattern.compile(".*"), false, IndexFilter.ALL, npm());
		assertEquals(3, bindings.length);

		IIndexBinding foo = index.findBindings("foo".toCharArray(), IndexFilter.ALL, npm())[0];
		IIndexBinding bar = index.findBindings("bar".toCharArray(), IndexFilter.ALL, npm())[0];
		IIndexBinding baz = index.findBindings("baz".toCharArray(), IndexFilter.ALL, npm())[0];

		assertEquals("foo", foo.getName());
		assertEquals("bar", bar.getName());
		assertEquals("baz", baz.getName());
		assertInstance(foo, ICPPFunction.class);
		assertInstance(bar, ICPPFunction.class);
		assertInstance(baz, ICPPFunction.class);
	}

	private static final String[] test_207320_data = new String[] { //
			"""
						template <class T>
						inline void testTemplate(T& aRef);

						class Temp {
						};
					""", //
			"""
						void main(void) {
						    Temp testFile;
						    testTemplate(testFile);
						}
					""" };

	@Test
	public void test_207320() {
		IBinding b0 = getBindingFromASTName("testTemplate(", 12);
		assertInstance(b0, ICPPFunction.class);
		assertInstance(b0, ICPPTemplateInstance.class);
	}

	private static final String[] test_206187_data = new String[] { //
			"""
						class testdef{

						public:
							void testagain();
						};

						typedef void TAny;

						inline void testCall(TAny* aExpected){}

					  testdef*  global_cBase;
					  testdef*& global_cBaseRef = global_cBase;
					""", //
			"""
						int main(void)
							{
								testdef*  local_cBase;
					          testdef*& local_cBaseRef = local_cBase;

								testCall( /*1*/ (void *) local_cBase);
					          testCall( /*2*/ local_cBase);

								testCall( /*3*/ (void *) local_cBaseRef);
					          testCall( /*4*/ local_cBaseRef);

								testCall( /*5*/ (void *) global_cBase);
					          testCall( /*6*/ global_cBase);

								testCall( /*7*/ (void *)global_cBaseRef);
					          testCall( /*8*/ global_cBaseRef);
							}
					""" };

	@Test
	public void test_206187() throws Exception {
		IBinding b1 = getBindingFromASTName("testCall( /*1*/", 8);
		IBinding b2 = getBindingFromASTName("testCall( /*2*/", 8);
		IBinding b3 = getBindingFromASTName("testCall( /*3*/", 8);
		IBinding b4 = getBindingFromASTName("testCall( /*4*/", 8);
		IBinding b5 = getBindingFromASTName("testCall( /*5*/", 8);
		IBinding b6 = getBindingFromASTName("testCall( /*6*/", 8);
		IBinding b7 = getBindingFromASTName("testCall( /*7*/", 8);
		IBinding b8 = getBindingFromASTName("testCall( /*8*/", 8);
	}

	private static final String[] test_188274_data = new String[] { //
			"""
					 template<typename T1>
					 class A {};

					 template<typename T2>
					 class B : public A<T2> {};

					 class C {};

					 B<C> b;
					""", //
			"""
					 void foo() {C c; B<int> b;}
					""" };

	@Test
	public void test_188274() throws Exception {
		IBinding b0 = getBindingFromASTName("C", 1);
		IBinding b1 = getBindingFromASTName("B", 1);
		assertInstance(b0, ICPPClassType.class);
		assertInstance(b1, ICPPClassType.class);
		assertInstance(b1, ICPPClassTemplate.class);
		assertInstance(b1, ICPPInstanceCache.class);

		ICPPInstanceCache ct = (ICPPInstanceCache) b1;
		ICPPSpecialization inst = ct
				.getInstance(new ICPPTemplateArgument[] { new CPPTemplateTypeArgument((IType) b0) });
		assertInstance(inst, ICPPClassType.class);
		ICPPClassType c2t = (ICPPClassType) inst;
		ICPPBase[] bases = c2t.getBases();
		assertEquals(1, bases.length);
		assertInstance(bases[0].getBaseClass(), ICPPClassType.class);
	}

	private static final String[] test_188324_data = new String[] { //
			"""
					 namespace ns {class A{};}
					""", //
			"""
					 ns::A a;
					 class B {};
					""" };

	@Test
	public void test_188324() throws Exception {
		IASTName name = findName("B", 1);
		IBinding b0 = getBindingFromASTName("ns::A", 2);
		assertInstance(b0, ICPPNamespace.class);
		ICPPNamespace ns = (ICPPNamespace) b0;
		assertEquals(0, ns.getNamespaceScope().getBindings(name, false, false).length);
	}

	private static final String[] test_185828_data = new String[] { //
			"""
						 template<typename T>
						 class C : public C<T> {};
					""", //
			"""
					 	 void foo() {
					      C<int>::unresolvable();
					   };
					""" };

	@Test
	public void test_185828() throws Exception {
		// Bug 185828 reports a StackOverflowException is thrown before we get here.
		// That the SOE is thrown is detected in BaseTestCase via an Error IStatus

		IBinding b0 = getBindingFromASTName("C<int>", 1);
		IBinding b1 = getBindingFromASTName("C<int>", 6);
		IBinding b2 = getProblemFromASTName("unresolvable", 12);

		assertInstance(b0, ICPPClassType.class);
		assertInstance(b0, ICPPClassTemplate.class);

		assertInstance(b1, ICPPClassType.class);
		assertInstance(b1, ICPPSpecialization.class);
	}

	private static final String[] test_184216_data = new String[] { //
			"""
						class MyClass {
						public:
							template<class T>
							T* MopGetObject(T*& aPtr)
								{ return 0; }


							template<class T>
							T*  MopGetObjectNoChaining(T*& aPtr)
							{ return 0; }

						};
					""", //
			"""
						int main() {
							MyClass* cls= new MyClass();
						}
					""" };

	@Test
	public void test_184216() throws Exception {
		IBinding b0 = getBindingFromASTName("MyClass*", 7);
		assertInstance(b0, ICPPClassType.class);
		ICPPClassType ct = (ICPPClassType) b0;
		ICPPMethod[] ms = ct.getDeclaredMethods(); // 184216 reports CCE thrown
		assertEquals(2, ms.length);
		assertInstance(ms[0], ICPPTemplateDefinition.class);
		assertInstance(ms[1], ICPPTemplateDefinition.class);
	}

	private static final String[] test_166954_data = new String[] { //
			"""
					  class cl;
						typedef cl* t1;
					  typedef t1 t2;
					""", //
			"""
					  void func(t2 a);
					  void func(int b);
					  void ref() {
					     cl* a;
					     func(a);
					  }
					""" };

	@Test
	public void test_166954() {
		IBinding b0 = getBindingFromASTName("func(a)", 4);
	}

	private static final String[] test_168020_data = new String[] { //
			"""
						class Base {
					  public:
					     void foo(int i);
					     int  fooint();
					     char* fooovr();
					     char* fooovr(int a);
					     char* fooovr(char x);
					  };
					""", //
			"""
					 void Base::foo(int i) {}
					 int Base::fooint() {return 0;}
					 char* Base::fooovr() {return 0;}
					 char* Base::fooovr(int a) {return 0;}
					 char* Base::fooovr(char x) {return 0;}

					 void refs() {
					   Base b;
					   b.foo(1);
					   b.fooint();
					   b.fooovr();
					   b.fooovr(1);
					   b.fooovr('a');
					 }
					""" };

	@Test
	public void test_168020() {
		getBindingFromASTName("foo(int i)", 3);
		getBindingFromASTName("fooint()", 6);
		getBindingFromASTName("fooovr()", 6);
		getBindingFromASTName("fooovr(int", 6);
		getBindingFromASTName("fooovr(char", 6);

		getBindingFromASTName("foo(1)", 3);
		getBindingFromASTName("fooint();", 6);
		getBindingFromASTName("fooovr();", 6);
		getBindingFromASTName("fooovr(1", 6);
		getBindingFromASTName("fooovr('", 6);
	}

	private static final String[] test_168054_data = new String[] { //
			"""
						class Base {
					  public:
					     void foo(int i);
					     int  foo2(int i);
					  };

					  void func(int k);
					  void func2(int i);
					""", //
			"""
					 void Base::foo(int i) {
					   i=2;
					 }
					 int Base::foo2(int j) {
					   j=2;
					 }
					 void func(int k) {
					  k=2;
					 }
					 void func2(int l) {
					  l=2;
					 }
					""" };

	@Test
	public void test_168054() {
		getBindingFromASTName("i=2", 1);
		getBindingFromASTName("j=2", 1);
		getBindingFromASTName("k=2", 1);
		getBindingFromASTName("l=2", 1);
	}

	private static final String[] test_176708_CCE_data = new String[] { //
			"""
					 namespace X {}
					""", //
			"""
					 namespace Y {
					    class Ambiguity {};
					    enum Ambiguity {A1,A2,A3};
					    void foo() {
					       Ambiguity problem;
					    }
					 }
					""" };

	@Test
	public void test_176708_CCE() throws Exception {
		IBinding binding = getBindingFromASTName("Y {", 1);
		assertTrue(binding instanceof ICPPNamespace);
		ICPPNamespace adapted = (ICPPNamespace) strategy.getIndex().adaptBinding(binding);
		IASTName name = findName("Ambiguity problem", 9);
		assertNotNull(name);
		IBinding binding2 = adapted.getNamespaceScope().getBinding(name, true);
	}

	private static final String[] test_176708_NPE_data = new String[] { //
			"""
					 namespace X {int i;}
					""", //
			"""
					 int a= X::i;
					""" };

	@Test
	public void test_176708_NPE() throws Exception {
		IBinding binding = getBindingFromASTName("i;", 1);
		assertTrue(binding instanceof ICPPVariable);
		IScope scope = binding.getScope();
	}

	private static final String[] test_180784_data = new String[] { //
			"""
						template<class T, class U, class V>
						class A {};
					""", //
			"""
						template<>
						class A<int, bool, double> {};
					""" };

	@Test
	public void test_180784() throws Exception {
		IBinding b0 = getBindingFromASTName("A<int, bool, double> {};", 20);
		assertInstance(b0, ICPPSpecialization.class);
		ICPPSpecialization s = (ICPPSpecialization) b0;
		IBinding b1 = s.getSpecializedBinding();
		assertInstance(b1, ICPPClassTemplate.class);
		ICPPClassTemplate t = (ICPPClassTemplate) b1;
		ICPPTemplateParameter[] ps = t.getTemplateParameters();
		assertNotNull(ps);
		assertEquals(3, ps.length);
		ICPPTemplateParameterMap map = s.getTemplateParameterMap();
		assertNotNull(map.getArgument(ps[0]));
		assertNotNull(map.getArgument(ps[1]));
		assertNotNull(map.getArgument(ps[2]));
	}

	private static final String[] test_180948_data = new String[] { //
			"""
						class A{};

						template<typename T>
						T id (T t) {return t;}

						template<>
						A id (A a) {return a;}

						int id(int x) {return x;}
					""", //
			"""
						void foo() {
							id(*new A());
							id(6);
						}
					""" };

	@Test
	public void test_180948() throws Exception {
		// Main check occurs in BaseTestCase - that no ClassCastException
		// is thrown during indexing
		IBinding b0 = getBindingFromASTName("id(*", 2);
		IBinding b1 = getBindingFromASTName("id(6", 2);
	}

	private static final String[] test_181735_data = new String[] { //
			"""
					 void func1(void);
					""", //
			"""
						int main(void) {
					      void* v= func1;
						}
					""" };

	@Test
	public void test_181735() throws DOMException {
		IBinding b0 = getBindingFromASTName("func1;", 5);
		assertTrue(b0 instanceof IFunction);
	}

	private static final String[] test_183843_data = new String[] { //
			"""
						class B {
					  public:
							class BB {
							public:
								int field;
							};
						};

						class A : public B::BB {};
					""", //
			"""
					  void foo() {
							A c;
							c.field;//comment
						}
					""" };

	@Test
	public void test_183843() throws DOMException {
		IBinding b0 = getBindingFromASTName("field;//", 5);
		assertTrue(b0 instanceof ICPPField);
	}

	private static final String[] testFuncWithTypedefForAnonymousStruct_190730_data = new String[] { //
			"""
					 typedef struct {
					    int utm;
					 } usertype;
					 void func(usertype t);
					""", //
			"""
					 void test() {
					    usertype ut;
					    func(ut);
					 }
					""" };

	@Test
	public void testFuncWithTypedefForAnonymousStruct_190730() throws Exception {
		IBinding b0 = getBindingFromASTName("func(", 4);
		assertTrue(b0 instanceof IFunction);
		IFunction f = (IFunction) b0;
		IParameter[] pars = f.getParameters();
		assertEquals(1, pars.length);
		IType type = pars[0].getType();
		assertTrue(type instanceof ITypedef);
		type = ((ITypedef) type).getType();
		assertTrue(type instanceof ICPPClassType);
	}

	private static final String[] testFuncWithTypedefForAnonymousEnum_190730_data = new String[] { //
			"""
					 typedef enum {
					    eItem
					 } userEnum;
					 void func(userEnum t);
					""", //
			"""
					 void test() {
					    userEnum ut;
					    func(ut);
					 }
					""" };

	@Test
	public void testFuncWithTypedefForAnonymousEnum_190730() throws Exception {
		IBinding b0 = getBindingFromASTName("func(", 4);
		assertTrue(b0 instanceof IFunction);
		IFunction f = (IFunction) b0;
		IParameter[] pars = f.getParameters();
		assertEquals(1, pars.length);
		IType type = pars[0].getType();
		assertTrue(type instanceof ITypedef);
		type = ((ITypedef) type).getType();
		assertTrue(type instanceof IEnumeration);
	}

	private static final String[] testIsSameAnonymousType_193962_data = new String[] { //
			"""
					 // no header needed
					""", //
			"""
					 typedef class {
					    int member;
					 } t_class;
					 typedef struct {
					    int member;
					 } t_struct;
					 typedef union {
					    int member;
					 } t_union;
					 typedef enum {
					    ei
					 } t_enum;
					""" };

	@Test
	public void testIsSameAnonymousType_193962() throws DOMException {
		// class
		IBinding tdAST = getBindingFromASTName("t_class;", 7);
		assertFalse(tdAST instanceof IIndexBinding);
		IBinding tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		IType tAST = ((ITypedef) tdAST).getType();
		IType tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// struct
		tdAST = getBindingFromASTName("t_struct;", 8);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// union
		tdAST = getBindingFromASTName("t_union;", 7);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// enum
		tdAST = getBindingFromASTName("t_enum;", 6);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof IEnumeration);
		assertTrue(tIndex instanceof IEnumeration);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));
	}

	private static final String[] testIsSameNestedAnonymousType_193962_data = new String[] { //
			"""
					 // no header needed
					""", //
			"""
					 namespace ns {
					 typedef class {
					    int member;
					 } t_class;
					 typedef struct {
					    int member;
					 } t_struct;
					 typedef union {
					    int member;
					 } t_union;
					 typedef enum {
					    ei
					 } t_enum;
					 };
					""" };

	@Test
	public void testIsSameNestedAnonymousType_193962() throws DOMException {
		// class
		IBinding tdAST = getBindingFromASTName("t_class;", 7);
		assertFalse(tdAST instanceof IIndexBinding);
		IBinding tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		IType tAST = ((ITypedef) tdAST).getType();
		IType tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// struct
		tdAST = getBindingFromASTName("t_struct;", 8);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// union
		tdAST = getBindingFromASTName("t_union;", 7);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof ICompositeType);
		assertTrue(tIndex instanceof ICompositeType);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));

		// enum
		tdAST = getBindingFromASTName("t_enum;", 6);
		assertFalse(tdAST instanceof IIndexBinding);
		tdIndex = strategy.getIndex().adaptBinding(tdAST);
		assertTrue(tdIndex instanceof IIndexBinding);
		assertTrue(tdAST instanceof ITypedef);
		assertTrue(tdIndex instanceof ITypedef);

		tAST = ((ITypedef) tdAST).getType();
		tIndex = ((ITypedef) tdIndex).getType();
		assertTrue(tAST instanceof IEnumeration);
		assertTrue(tIndex instanceof IEnumeration);
		assertTrue(tAST.isSameType(tIndex));
		assertTrue(tIndex.isSameType(tAST));
	}

	private static final String[] testAdvanceUsingDeclaration_217102_data = new String[] { //
			"""
						namespace FOO {
							namespace BAR {
							    class Bar;
							}
							class Foo {
								BAR::Bar * Test(BAR::Bar * bar);
							};
						}
					""", //
			"""
						namespace FOO {
						    using BAR::Bar;

						    Bar* Foo::Test(Bar* pBar) {
						       return pBar;
						    }
						}
					""" };

	@Test
	public void testAdvanceUsingDeclaration_217102() throws Exception {
		IBinding cl = getBindingFromASTName("Bar* Foo", 3);

		assertEquals("Bar", cl.getName());
		assertTrue(cl instanceof ICPPClassType);
		assertEquals("BAR", cl.getScope().getScopeName().toString());

		cl = getBindingFromASTName("Bar* pBar", 3);
		assertEquals("Bar", cl.getName());
		assertTrue(cl instanceof ICPPClassType);
		assertEquals("BAR", cl.getScope().getScopeName().toString());
	}

	private static final String[] testAnonymousUnion_216791_data = new String[] { //
			"""
					 struct outer {
					    union {
					       int var1;
					    };
					 };
					""", //
			"""
					 void test() {
					    struct outer x;
					    x.var1=1;
					 }
					""" };

	@Test
	public void testAnonymousUnion_216791() throws DOMException {
		// struct
		IBinding b = getBindingFromASTName("var1=", 4);
		assertTrue(b instanceof IField);
		IField f = (IField) b;
		IScope outer = f.getCompositeTypeOwner().getScope();
		assertTrue(outer instanceof ICPPClassScope);
		assertEquals("outer", outer.getScopeName().toString());
	}

	private static final String[] testAnonymousStruct_216791_data = new String[] { //
			"""
					 union outer {
					    struct {
					       int var1;
					    };
					    struct {
					       int var2;
					    } hide;
					 };
					""", //
			"""
					 void test() {
					    union outer x;
					    x.var1=1;
					    x.var2= 2; // must be a problem
					 }
					""" };

	@Test
	public void testAnonymousStruct_216791() throws DOMException {
		// struct
		IBinding b = getBindingFromASTName("var1=", 4);
		assertTrue(b instanceof IField);
		IField f = (IField) b;
		IScope outer = f.getCompositeTypeOwner().getScope();
		assertTrue(outer instanceof ICPPClassScope);
		assertEquals("outer", outer.getScopeName().toString());

		getProblemFromASTName("var2=", 4);
	}

	private static final String[] testUsingDirective_216527_data = new String[] { //
			"""
					 namespace ns {
					 int v;
					 };
					 using namespace ns;
					""", //
			"""
					 void test() {
					    v=1;
					 }
					""" };

	@Test
	public void testUsingDirective_216527() throws Exception {
		IBinding b = getBindingFromASTName("v=", 1);
		assertTrue(b instanceof IVariable);
		IVariable v = (IVariable) b;
		IScope scope = v.getScope();
		assertTrue(scope instanceof ICPPNamespaceScope);
		assertEquals("ns", scope.getScopeName().toString());
	}

	private static final String[] testNamespaceComposition_200673_data = new String[] { //
			"""
					 namespace NSA {
					 int a;
					 }
					 namespace NSB {
					 int b;
					 }
					 namespace NSAB {
					    using namespace NSA;
					    using namespace NSB;
					 }
					""", //
			"""
					 void f() {
					   NSAB::a= NSAB::b;
					 }
					""" };

	@Test
	public void testNamespaceComposition_200673() throws Exception {
		IBinding a = getBindingFromASTName("a=", 1);
		assertTrue(a instanceof IVariable);
		IVariable v = (IVariable) a;
		IScope scope = v.getScope();
		assertTrue(scope instanceof ICPPNamespaceScope);
		assertEquals("NSA", scope.getScopeName().toString());

		IBinding b = getBindingFromASTName("b;", 1);
		assertTrue(b instanceof IVariable);
		v = (IVariable) b;
		scope = v.getScope();
		assertTrue(scope instanceof ICPPNamespaceScope);
		assertEquals("NSB", scope.getScopeName().toString());
	}

	private static final String[] testEndlessLoopWithUsingDeclaration_209813_data = new String[] { //
			"""
					 namespace N { namespace M {}}
					""", //
			"""
					 namespace N {using namespace N::M;}
					 using namespace N;
					 void test() {x;}
					""" };

	@Test
	public void testEndlessLoopWithUsingDeclaration_209813() throws DOMException {
		getProblemFromASTName("x;", 1);
	}

	private static final String[] testClassRedeclarationAfterReference_229571_data = new String[] { //
			"""
					 class MyClass {};
					""", //
			"""
					 void test(MyClass* ptr);
					 class MyClass;
					""" };

	@Test
	public void testClassRedeclarationAfterReference_229571() throws Exception {
		IBinding cl = getBindingFromASTName("MyClass;", 7);
		IFunction fn = getBindingFromASTName("test(", 4, IFunction.class);
		IType type = fn.getType().getParameterTypes()[0];
		assertInstance(type, IPointerType.class);
		type = ((IPointerType) type).getType();
		assertInstance(cl, IType.class);
		assertSameType(type, (IType) cl);
	}

	private static final String[] testMemberFunctionDisambiguationByCVness_238409_data = new String[] { //
			"""
					 class A {
					 public:
					    void foo() const volatile;
					    void foo() volatile;
					    void foo() const;
					    void foo();
					    void bar() const volatile;
					    void bar() volatile;
					    void bar() const;
					    void bar();
					 };
					""", //
			"""
					 void A::foo() const volatile { bar();/*1*/ }
					 void A::foo() volatile       { bar();/*2*/ }
					 void A::foo() const          { bar();/*3*/ }
					 void A::foo()                { bar();/*4*/ }
					 void test() {
					   A a;
					   const A ca;
					   volatile A va;
					   const volatile A cva;
					   cva.bar();/*5*/
					   va.bar();/*6*/
					   ca.bar();/*7*/
					   a.bar();/*8*/
					 }
					""" };

	@Test
	public void testMemberFunctionDisambiguationByCVness_238409() throws Exception {
		ICPPMethod bar_cv = getBindingFromASTName("bar();/*1*/", 3, ICPPMethod.class);
		ICPPMethod bar_v = getBindingFromASTName("bar();/*2*/", 3, ICPPMethod.class);
		ICPPMethod bar_c = getBindingFromASTName("bar();/*3*/", 3, ICPPMethod.class);
		ICPPMethod bar = getBindingFromASTName("bar();/*4*/", 3, ICPPMethod.class);
		ICPPFunctionType bar_cv_ft = bar_cv.getType();
		ICPPFunctionType bar_v_ft = bar_v.getType();
		ICPPFunctionType bar_c_ft = bar_c.getType();
		ICPPFunctionType bar_ft = bar.getType();

		assertTrue(bar_cv_ft.isConst());
		assertTrue(bar_cv_ft.isVolatile());
		assertTrue(!bar_v_ft.isConst());
		assertTrue(bar_v_ft.isVolatile());
		assertTrue(bar_c_ft.isConst());
		assertTrue(!bar_c_ft.isVolatile());
		assertTrue(!bar_ft.isConst());
		assertTrue(!bar_ft.isVolatile());

		bar_cv = getBindingFromASTName("bar();/*5*/", 3, ICPPMethod.class);
		bar_v = getBindingFromASTName("bar();/*6*/", 3, ICPPMethod.class);
		bar_c = getBindingFromASTName("bar();/*7*/", 3, ICPPMethod.class);
		bar = getBindingFromASTName("bar();/*8*/", 3, ICPPMethod.class);
		bar_cv_ft = bar_cv.getType();
		bar_v_ft = bar_v.getType();
		bar_c_ft = bar_c.getType();
		bar_ft = bar.getType();

		assertTrue(bar_cv_ft.isConst());
		assertTrue(bar_cv_ft.isVolatile());
		assertTrue(!bar_v_ft.isConst());
		assertTrue(bar_v_ft.isVolatile());
		assertTrue(bar_c_ft.isConst());
		assertTrue(!bar_c_ft.isVolatile());
		assertTrue(!bar_ft.isConst());
		assertTrue(!bar_ft.isVolatile());
	}

	private static final String[] testAdjustmentOfParameterTypes_239975_data = new String[] { //
			"""
						typedef char t[12];
						void test1(char *);
						void test2(char []);
						void test3(t);
					""", //
			"""
						void xx() {
						   char* x= 0;
						   test1(x);
						   test2(x); // problem binding here
						   test3(x); // problem binding here
						}
					""" };

	@Test
	public void testAdjustmentOfParameterTypes_239975() throws Exception {
		getBindingFromASTName("test1(x)", 5, ICPPFunction.class);
		getBindingFromASTName("test2(x)", 5, ICPPFunction.class);
		getBindingFromASTName("test3(x)", 5, ICPPFunction.class);
	}

	private static final String[] testClassTypes_98171_data = new String[] { //
			"""
					 class A {
					    A();
					    void l();
					    void e;
					    class M {};
					 };
					 class B {
					    B();
					    void m();
					    void f;
					    class N {};
					 };
					 class C : B {
					    C();
					    void n();
					    int g;
					    class O {};
					 };
					 template<typename T> class CT : B {
					    CT();
					    void n();
					    T g;
					    class O {};
					 };
					 template<> class CT<char> : A {
					    CT(); CT(int);
					    void o();
					    int h;
					    class P {};
					 };
					 template<typename S> class Container {
					    class C : B {
					       C();
					       void n();
					       int g;
					       class O {};
					    };
					    template<typename T> class CT : B {
					       CT();
					       void n();
					       T g;
					       class O {};
					    };
					 };
						template<> class Container<char>::C : A {
							C(); C(int);
							void o();
							int h;
							class P {};
						};
						template<> template<typename T> class Container<char>::CT : A {
							CT(); CT(int);
							void o();
							int h;
							class P {};
						};
					""", //
			"""
					 C c;
					 CT<int> ct;
					 CT<char> ctinst;
					 Container<int>::C spec;
					 Container<int>::CT<int> spect;
					 Container<char>::C espec;
					 Container<char>::CT<int> espect;
					""" };

	@Test
	public void testClassTypes_98171() throws Exception {
		// regular class
		ICPPClassType ct = getBindingFromASTName("C", 1);
		assertBindings(new String[] { "B" }, ct.getBases());
		assertBindings(new String[] { "n", "m", "B", "C" }, ct.getAllDeclaredMethods());
		assertBindings(new String[] { "C", "C" }, ct.getConstructors());
		assertBindings(new String[] { "g" }, ct.getDeclaredFields());
		assertBindings(new String[] { "n", "C" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "f", "g" }, ct.getFields());
		assertBindings(new String[] { "m", "n", "C", "C", "~C", "B", "B", "~B", "operator =", "operator =" },
				ct.getMethods());
		assertBindings(new String[] { "O" }, ct.getNestedClasses());

		// class template
		ct = getBindingFromASTName("CT<int>", 2);
		assertInstance(ct, ICPPClassTemplate.class);
		assertBindings(new String[] { "B" }, ct.getBases());
		assertBindings(new String[] { "n", "m", "B", "CT" }, ct.getAllDeclaredMethods());
		assertBindings(new String[] { "CT", "CT" }, ct.getConstructors());
		assertBindings(new String[] { "g" }, ct.getDeclaredFields());
		assertBindings(new String[] { "n", "CT" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "f", "g" }, ct.getFields());
		assertBindings(new String[] { "m", "n", "CT", "CT", "~CT", "B", "B", "~B", "operator =", "operator =" },
				ct.getMethods());
		assertBindings(new String[] { "O" }, ct.getNestedClasses());

		// class template instance
		ct = getBindingFromASTName("CT<int>", 7);
		assertInstance(ct, ICPPTemplateInstance.class);
		assertBindings(new String[] { "B" }, ct.getBases());
		assertBindings(new String[] { "n", "m", "B", "CT" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "CT", "CT" }, ct.getConstructors());
		assertBindings(new String[] { "g" }, ct.getDeclaredFields());
		assertBindings(new String[] { "n", "CT" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "f", "g" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "m", "n", "CT", "CT", "~CT", "B", "B", "~B", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "O" }, ct.getNestedClasses());

		// explicit class template instance
		ct = getBindingFromASTName("CT<char>", 8);
		assertInstance(ct, ICPPTemplateInstance.class);
		assertBindings(new String[] { "A" }, ct.getBases());
		assertBindings(new String[] { "o", "l", "A", "CT", "CT" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "CT", "CT", "CT" }, ct.getConstructors());
		assertBindings(new String[] { "h" }, ct.getDeclaredFields());
		assertBindings(new String[] { "o", "CT", "CT" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "e", "h" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "l", "o", "CT", "CT", "CT", "~CT", "A", "A", "~A", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "P" }, ct.getNestedClasses());

		// class specialization
		ct = getBindingFromASTName("C spec", 1);
		assertInstance(ct, ICPPClassSpecialization.class);
		assertBindings(new String[] { "B" }, ct.getBases());
		assertBindings(new String[] { "n", "m", "B", "C" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "C", "C" }, ct.getConstructors());
		assertBindings(new String[] { "g" }, ct.getDeclaredFields());
		assertBindings(new String[] { "n", "C" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "f", "g" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "m", "n", "C", "C", "~C", "B", "B", "~B", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "O" }, ct.getNestedClasses());

		// class template specialization
		ct = getBindingFromASTName("CT<int> spect", 2);
		assertInstance(ct, ICPPClassTemplate.class, ICPPClassSpecialization.class);
		assertBindings(new String[] { "B" }, ct.getBases());
		assertBindings(new String[] { "n", "m", "B", "CT" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "CT", "CT" }, ct.getConstructors());
		assertBindings(new String[] { "g" }, ct.getDeclaredFields());
		assertBindings(new String[] { "n", "CT" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "f", "g" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "m", "n", "CT", "CT", "~CT", "B", "B", "~B", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "O" }, ct.getNestedClasses());

		// explicit class specialization
		ct = getBindingFromASTName("C espec", 1);
		assertInstance(ct, ICPPClassSpecialization.class);
		assertBindings(new String[] { "A" }, ct.getBases());
		assertBindings(new String[] { "o", "l", "A", "C", "C" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "C", "C", "C" }, ct.getConstructors());
		assertBindings(new String[] { "h" }, ct.getDeclaredFields());
		assertBindings(new String[] { "o", "C", "C" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "e", "h" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "l", "o", "C", "C", "C", "~C", "A", "A", "~A", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "P" }, ct.getNestedClasses());

		// explicit class template specialization
		ct = getBindingFromASTName("CT<int> espect", 7);
		assertInstance(ct, ICPPTemplateInstance.class);
		assertBindings(new String[] { "A" }, ct.getBases());
		assertBindings(new String[] { "o", "l", "A", "CT", "CT" }, ClassTypeHelper.getAllDeclaredMethods(ct));
		assertBindings(new String[] { "CT", "CT", "CT" }, ct.getConstructors());
		assertBindings(new String[] { "h" }, ct.getDeclaredFields());
		assertBindings(new String[] { "o", "CT", "CT" }, ct.getDeclaredMethods());
		assertBindings(new String[] { "e", "h" }, ClassTypeHelper.getFields(ct));
		assertBindings(new String[] { "l", "o", "CT", "CT", "CT", "~CT", "A", "A", "~A", "operator =", "operator =" },
				ClassTypeHelper.getMethods(ct));
		assertBindings(new String[] { "P" }, ct.getNestedClasses());
	}

	private static final String[] testOverloadedFunctionFromIndex_256240_data = new String[] { //
			"""
						void func(const int* x) {}
					""", //
			"""
						void func(int* p) {
					      const int* q = p;
							func(q);
						}
					""" };

	@Test
	public void testOverloadedFunctionFromIndex_256240() throws Exception {
		getBindingFromASTName("func(q", 4, ICPPFunction.class);
	}

	private static final String[] testNestedClasses_259683_data = new String[] { //
			"""
						class A {
						  class B;
						};
						class A::B {
						  void m();
						};
					""", //
			"""
						void A::B::m() {}
					""" };

	@Test
	public void testNestedClasses_259683() throws Exception {
		getBindingFromASTName("A::B::m", 7, ICPPMethod.class);
	}

	private static final String[] testLookupScopeForConversionNames_267221_data = new String[] { //
			"""
						namespace ns {
							struct S {
								int a;
							};
						}
						class A {
							public:
								template<typename T> operator T*(){return 0;};
						};
					""", //
			"""
						namespace ns {
							void bla() {
								A a;
								a.operator S *();
							}
						}
					""" };

	@Test
	public void testLookupScopeForConversionNames_267221() throws Exception {
		getBindingFromASTName("operator S *", 12, ICPPMethod.class);
	}

	private void assertBindings(String[] expected, ICPPBase[] bases) throws DOMException {
		IBinding[] bindings = new IBinding[bases.length];
		for (int i = 0; i < bindings.length; i++) {
			bindings[i] = bases[i].getBaseClass();
		}
		assertBindings(expected, bindings);
	}

	private void assertBindings(String[] expected, IBinding[] binding) {
		String[] actual = new String[binding.length];
		for (int i = 0; i < actual.length; i++) {
			actual[i] = binding[i].getName();
		}
		Arrays.sort(actual);
		Arrays.sort(expected);
		assertEquals(toString(expected), toString(actual));
	}

	private String toString(String[] actual) {
		StringBuilder buf = new StringBuilder();
		buf.append('{');
		boolean isFirst = true;
		for (String val : actual) {
			if (!isFirst) {
				buf.append(',');
			}
			buf.append(val);
			isFirst = false;
		}
		buf.append('}');
		return buf.toString();
	}

	private static final String[] testLateDefinitionOfInheritance_292749_data = new String[] { //
			"""
						class Derived;
					  class X {
					     Derived* d;
					  };
					  class Base {};
					  void useBase(Base* b);
					""", //
			"""
					  class Derived : Base {};
						void test() {
					      X x;
					      useBase(x.d);
						}
					""" };

	@Test
	public void testLateDefinitionOfInheritance_292749() throws Exception {
		getBindingFromFirstIdentifier("useBase(x.d)", ICPPFunction.class);
	}

	private static final String[] testUsingDeclaration_300019_data = new String[] { //
			"""
					 namespace one {
					   void fx();
					   void fx(int);
					   void fx(int, int);
					 }
					 namespace two {
					   using one::fx;
					 }
					""", //
			"""
					 void test() {
					    two::fx();
					    two::fx(1);
					    two::fx(1,1);
					 }
					""" };

	@Test
	public void testUsingDeclaration_300019() throws Exception {
		getBindingFromASTName("fx();", 2, ICPPFunction.class);
		getBindingFromASTName("fx(1);", 2, ICPPFunction.class);
		getBindingFromASTName("fx(1,1);", 2, ICPPFunction.class);
	}

	private static final String[] testElaboratedTypeSpecifier_303739_data = new String[] { //
			"""
						struct YetAnotherTest {
						  void test();
						  friend class InnerClass3;
						  class InnerClass3 {
						    void f() {
						      member=0;
						    }
						    int member;
						  };
						  InnerClass3 arr[32];
						};
					""", //
			"""
						void YetAnotherTest::test() {
						  arr[0].member=0;
						}
					""" };

	@Test
	public void testElaboratedTypeSpecifier_303739() throws Exception {
		getBindingFromASTName("member=0", -2, ICPPField.class);
	}

	private static final String[] testProblemInIndexBinding_317146_data = new String[] { //
			"""
						typedef int xxx::* MBR_PTR;
					""", //
			"""
						void test() {
							MBR_PTR x;
						}
					""" };

	@Test
	public void testProblemInIndexBinding_317146() throws Exception {
		ITypedef td = getBindingFromASTName("MBR_PTR", 0, ITypedef.class);
		ICPPPointerToMemberType ptrMbr = (ICPPPointerToMemberType) td.getType();
		IType t = ptrMbr.getMemberOfClass();
		assertInstance(t, ISemanticProblem.class);
	}

	private static final String[] testFunctionsWithManyParameters_319186_data = new String[] { //
			"""
						void f255(
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int);
						void f256(
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int,
					     int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int);
					""", //
			"""
						void test() {
					     f255(
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);
					     f256(
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
					          0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);
						}
					""" };

	@Test
	public void testFunctionsWithManyParameters_319186() throws Exception {
		getBindingFromASTName("f255", 0);
		getBindingFromASTName("f256", 0);
	}

	private static final String[] testChar16_319186_data = new String[] { //
			"""
					 void f(char16_t x);
					 void f(char32_t x);
					""", //
			"""
					 	void test() {
					     char16_t c16;
					     char32_t c32;
					     f(c16); f(c32);
					 }
					""" };

	@Test
	public void testChar16_319186() throws Exception {
		IFunction f = getBindingFromASTName("f(c16)", 1);
		assertEquals("char16_t", ASTTypeUtil.getType(f.getType().getParameterTypes()[0]));

		f = getBindingFromASTName("f(c32)", 1);
		assertEquals("char32_t", ASTTypeUtil.getType(f.getType().getParameterTypes()[0]));
	}

	private static final String[] test_326778_data = new String[] { //
			"""
						namespace ns {
							extern int* var;
							void fun();
							typedef int Type;
						}
						using ns::var;
						using ns::fun;
						using ns::Type;
					""", //
			"""
						using namespace ::ns;
						void sabel() {
						  var = 0;
						  fun();
						  Type x;
						}
					""" };

	@Test
	public void test_326778() throws Exception {
		IVariable v = getBindingFromASTName("var", 0);
		IFunction f = getBindingFromASTName("fun", 0);
		ITypedef t = getBindingFromASTName("Type", 0);
	}

	private static final String[] test_356982_data = new String[] { //
			"""
						struct base {
						  virtual void operator+(base const &) {}
						  virtual void operator-(base const &) {}
						};
					""", //
			"""
						struct inter : public base {
						  virtual void operator+(base const &) {}
						};
						struct sub : public inter {
						  void doSomething() {
						    base *left, *right;

						    *left + *right;
						    *left - *right;
						  }
						};
					""" };

	@Test
	public void test_356982() throws Exception {
		IASTName name = findName("+ ", 1);
		assertTrue(name instanceof IASTImplicitName);
		assertEquals("base", name.resolveBinding().getOwner().getName());

		name = findName("- ", 1);
		assertTrue(name instanceof IASTImplicitName);
		assertEquals("base", name.resolveBinding().getOwner().getName());
	}

	private static final String[] test_457503_data = new String[] { //
			"""
						class A {};
					""", //
			"""
						void waldo(A p) {}

						namespace ns {

						void waldo() {}

						void test(A a) {
						  waldo(a);
						}

						}
					""" };

	@Test
	public void test_457503() throws Exception {
		checkBindings();
	}

	private static final String[] testInvalidOwner_412766_data = new String[] { //
			"""
						class A {
						  class B;
						};
					""", //
			"""
						class D : public A {};
						class D::B {};
					""" };

	@Test
	public void testInvalidOwner_412766() throws Exception {
		getProblemFromFirstIdentifier("B {}");
	}

	private static final String[] testTemplateArgumentResolution_450888_data = new String[] { //
			"""
						template <class T>
						struct A {
						};

						template <class U>
						struct B : public A<typename U::t> {
						};

						template <typename T>
						struct C {
						  typedef T t;
						  void waldo(A<t>* p);
						};
					""", //
			"""
						struct E {
						  void test() {
						    waldo(new B<E>());
						  }
						};
					""" };

	@Test
	public void testTemplateArgumentResolution_450888() throws Exception {
		getProblemFromFirstIdentifier("waldo"); // waldo is unresolved because E doesn't extend C.
		IASTTranslationUnit ast = strategy.getAst(0);
		ITranslationUnit tu = ast.getOriginatingTranslationUnit();
		IWorkingCopy workingCopy = tu.getWorkingCopy();
		IBuffer buffer = workingCopy.getBuffer();
		buffer.setContents(buffer.getContents().replace("E {", "E : public C<int> {"));
		// Release and re-acquire the index lock to clear the caches.
		getIndex().releaseReadLock();
		getIndex().acquireReadLock();
		ast = workingCopy.getAST(strategy.getIndex(), ITranslationUnit.AST_SKIP_INDEXED_HEADERS);
		checkBindings(ast);
	}

	private static final String[] testIssue_254_data = new String[] { //
			"""
					 struct MyClass {
					   MyClass();
					   struct MyInnerClass;
					 };
					""", //
			"""
					 struct MyClass::MyInnerClass {
					 	MyInnerClass(bool a, bool b) {
					 	}
					 };

					 MyClass::MyClass() {
					 	new MyInnerClass(true, true);
					 }
					""" };

	@Test
	public void testIssue_254() throws Exception {
		checkBindings();
	}

	private static final String[] testStructNameIntroducedInNamespace_data = new String[] { //
			"""
					 // no header needed
					""", //
			"""
						void introducing_in_global_ns(struct struct_in_global_ns *arg) {}

						class UsingStructFromGlobalNamespace {
							struct_in_global_ns *p;
						};

						UsingStructFromGlobalNamespace usingStructFromGlobalNs;

						namespace named {
						void introducing_in_named_ns(struct struct_in_named_ns *arg) {}
						}

						class UsingStructFromNamespaceNs {
							named::struct_in_named_ns *p;
						};

						UsingStructFromNamespaceNs usingStructFromNamespaceNs;

						namespace {
						void introducing_in_anonymous_ns(struct struct_in_anonymous_ns *arg) {}
						}

						class UsingStructFromAnonymousNs {
							struct_in_anonymous_ns *p;
						};

						UsingStructFromAnonymousNs usingStructFromAnonymousNs;
					""" };

	@Test
	public void testStructNameIntroducedInNamespace() throws Exception {
		checkBindings();
	}

	private static final String[] testFuncDefnFromIndex_data = new String[] { //
			"""
					 constexpr int getNum(int) { return 3; }
					 constexpr int getNum(long) { return 6; }
					""", //
			"""
					 constexpr int getNum(int);
					 constexpr int getNum(long);
					 constexpr int v3 = getNum((int)0);
					 constexpr int v6 = getNum((long)0);
					""" };

	@Test
	public void testFuncDefnFromIndex() throws Exception {
		ICPPVariable v3 = getBindingFromASTName("v3 ", 2, ICPPVariable.class);
		ICPPVariable v6 = getBindingFromASTName("v6 ", 2, ICPPVariable.class);
		assertEquals(3, v3.getInitialValue().numberValue().intValue());
		assertEquals(6, v6.getInitialValue().numberValue().intValue());
	}
}
