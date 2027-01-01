/*******************************************************************************
 * Copyright (c) 2006, 2013 Wind River Systems, Inc. and others.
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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.cdt.core.dom.ast.DOMException;
import org.eclipse.cdt.core.dom.ast.IBasicType;
import org.eclipse.cdt.core.dom.ast.IBinding;
import org.eclipse.cdt.core.dom.ast.ICompositeType;
import org.eclipse.cdt.core.dom.ast.IEnumeration;
import org.eclipse.cdt.core.dom.ast.IEnumerator;
import org.eclipse.cdt.core.dom.ast.IField;
import org.eclipse.cdt.core.dom.ast.IFunction;
import org.eclipse.cdt.core.dom.ast.IParameter;
import org.eclipse.cdt.core.dom.ast.IScope;
import org.eclipse.cdt.core.dom.ast.IType;
import org.eclipse.cdt.core.dom.ast.ITypedef;
import org.eclipse.cdt.core.dom.ast.IVariable;
import org.eclipse.cdt.core.dom.ast.c.ICCompositeTypeScope;
import org.eclipse.cdt.core.index.IIndexBinding;
import org.junit.jupiter.api.Test;

/**
 * For testing PDOM binding resolution
 */
public abstract class IndexCBindingResolutionBugsTest extends IndexBindingResolutionTestBase {

	public static class SingleProjectTest extends IndexCBindingResolutionBugsTest {
		public SingleProjectTest() {
			setStrategy(new SinglePDOMTestStrategy(false));
		}
	}

	public static class ProjectWithDepProjTest extends IndexCBindingResolutionBugsTest {
		public ProjectWithDepProjTest() {
			setStrategy(new ReferencedProject(false));
		}
	}

	private static final String[] testBug175267_data = new String[] { //
			"""
					 #include <stdio.h>
					 void func1(void) {
						    int i = 0;
						    for (i=0; i<10;i++) {
						        printf("%i", i);
						    }
						}
					""", //
			"""
					  #include "header.h"

						int main(void) {
						    while (1) {
						        func1();
						    }
						    return 0;
						}
					""" };

	@Test
	public void testBug175267() throws DOMException {
		IBinding b0 = getBindingFromASTName("func1()", 5);
		assertTrue(b0 instanceof IFunction);
		IFunction f0 = (IFunction) b0;
		IParameter[] params = f0.getParameters();
		assertEquals(0, params.length);
		IType returnType = f0.getType().getReturnType();
		assertTrue(returnType instanceof IBasicType);
		assertEquals(IBasicType.Kind.eVoid, ((IBasicType) returnType).getKind());
	}

	private static final String[] testBug181735_data = new String[] { //
			"""
					  void func1(void);
					""", //
			"""
					  #include "header.h"

						int main(void) {
					      void* v= func1;
						}
					""" };

	@Test
	public void testBug181735() throws DOMException {
		IBinding b0 = getBindingFromASTName("func1;", 5);
		assertTrue(b0 instanceof IFunction);
	}

	private static final String[] testFuncWithTypedefForAnonymousStruct_190730_data = new String[] { //
			"""
					 typedef struct {
					    int utm;
					 } usertype;
					 void func(usertype t);
					""", //
			"""
					 #include "header.h"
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
		assertInstance(type, ITypedef.class);
		type = ((ITypedef) type).getType();
		assertInstance(type, ICompositeType.class);
	}

	private static final String[] testFuncWithTypedefForAnonymousEnum_190730_data = new String[] { //
			"""
					 typedef enum {
					    eItem
					 } userEnum;
					 void func(userEnum t);
					""", //
			"""
					 #include "header.h"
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
		assertInstance(type, ITypedef.class);
		type = ((ITypedef) type).getType();
		assertInstance(type, IEnumeration.class);
		assertTrue(type instanceof IEnumeration);
	}

	private static final String[] testAstIndexConflictVariable_Bug195127_data = new String[] { //
			"""
					 int globalVar;
					""", //
			"""
					 // don't include header
					 char globalVar;
					""" };

	@Test
	public void testAstIndexConflictVariable_Bug195127() throws Exception {
		fakeFailForMultiProject();
		IBinding b0 = getBindingFromASTName("globalVar;", 9);
		assertTrue(b0 instanceof IVariable);
		IVariable v = (IVariable) b0;
		IType type = v.getType();
		assertTrue(type instanceof IBasicType);
		assertTrue(((IBasicType) type).getKind() == IBasicType.Kind.eChar);
	}

	private static final String[] testAstIndexConflictFunction_Bug195127_data = new String[] { //
			"""
					 int globalFunc();
					""", //
			"""
					 // don't include header
					 char globalFunc();
					""" };

	@Test
	public void testAstIndexConflictFunction_Bug195127() throws Exception {
		fakeFailForMultiProject();
		IBinding b0 = getBindingFromASTName("globalFunc(", 10);
		assertTrue(b0 instanceof IFunction);
		IFunction f = (IFunction) b0;
		IType type = f.getType().getReturnType();
		assertTrue(type instanceof IBasicType);
		assertTrue(((IBasicType) type).getKind() == IBasicType.Kind.eChar);
	}

	private static final String[] testAstIndexConflictStruct_Bug195127_data = new String[] { //
			"""
					 struct astruct {
					    int member;
					 };
					""", //
			"""
					 // don't include header
					 struct astruct {
					    char member;
					    int additionalMember;
					 };
					""" };

	@Test
	public void testAstIndexConflictStruct_Bug195127() throws Exception {
		fakeFailForMultiProject();
		IBinding b0 = getBindingFromASTName("astruct", 7);
		assertTrue(b0 instanceof ICompositeType);
		ICompositeType ct = (ICompositeType) b0;
		IField[] fields = ct.getFields();
		assertEquals(2, fields.length);
		IField member = fields[0];
		IField additionalMember = fields[1];
		if (member.getName().equals("additionalMember")) {
			IField h = member;
			member = additionalMember;
			additionalMember = h;
		}
		assertEquals("member", member.getName());
		assertEquals("additionalMember", additionalMember.getName());
		IType type = member.getType();
		assertTrue(type instanceof IBasicType);
		assertTrue(((IBasicType) type).getKind() == IBasicType.Kind.eChar);
	}

	private static final String[] testAstIndexConflictEnumerator_Bug195127_data = new String[] { //
			"""
					 enum anenum {
					    eItem0
					 };
					""", //
			"""
					 // don't include header
					 enum anenum {
					    eItem0, eItem1
					 };
					""" };

	@Test
	public void testAstIndexConflictEnumerator_Bug195127() throws Exception {
		fakeFailForMultiProject();
		IBinding b0 = getBindingFromASTName("anenum", 6);
		assertTrue(b0 instanceof IEnumeration);
		IEnumeration enumeration = (IEnumeration) b0;
		IEnumerator[] enumerators = enumeration.getEnumerators();
		assertEquals(2, enumerators.length);
	}

	private static final String[] testAstIndexConflictTypedef_Bug195127_data = new String[] { //
			"""
					 typedef int atypedef;
					""", //
			"""
					 // don't include header
					 typedef char atypedef;
					""" };

	@Test
	public void testAstIndexConflictTypedef_Bug195127() throws Exception {
		fakeFailForMultiProject();
		IBinding b0 = getBindingFromASTName("atypedef;", 8);
		assertTrue(b0 instanceof ITypedef);
		ITypedef t = (ITypedef) b0;
		IType type = t.getType();
		assertTrue(type instanceof IBasicType);
		assertTrue(((IBasicType) type).getKind() == IBasicType.Kind.eChar);
	}

	private static final String[] testAstIndexStructFwdDecl_Bug195227_data = new String[] { //
			"""
					 struct st_20070703 {
					    int member;
					 };
					""", //
			"""
					 #include "header.h"
					 struct st_20070703;
					 void func(struct st_20070703* x) {
					    x->member= 0;
					 }
					""" };

	@Test
	public void testAstIndexStructFwdDecl_Bug195227() throws Exception {
		IBinding b0 = getBindingFromASTName("member=", 6);
		assertTrue(b0 instanceof IField);
	}

	private static final String[] testAstIndexFwdDecl_Bug195227_data = new String[] { //
			"""
					 struct astruct {
					    int member;
					 };
					 enum anenum {
					    eItem0
					 };
					""", //
			"""
					 #include "header.h"
					 struct astruct;
					 enum anenum;
					 void func(struct astruct a, enum anenum b) {
					 }
					""" };

	@Test
	public void testAstIndexFwdDecl_Bug195227() throws Exception {
		IBinding b0 = getBindingFromASTName("astruct;", 7);
		IBinding b1 = getBindingFromASTName("anenum;", 6);
		assertTrue(b0 instanceof ICompositeType);
		ICompositeType t = (ICompositeType) b0;
		IField[] f = t.getFields();
		assertEquals(1, f.length);
		assertTrue(b1 instanceof IEnumeration);
		IEnumeration e = (IEnumeration) b1;
		IEnumerator[] ei = e.getEnumerators();
		assertEquals(1, ei.length);

		b0 = getBindingFromASTName("astruct a", 7);
		b1 = getBindingFromASTName("anenum b", 6);
		assertTrue(b0 instanceof ICompositeType);
		t = (ICompositeType) b0;
		f = t.getFields();
		assertEquals(1, f.length);
		assertTrue(b1 instanceof IEnumeration);
		e = (IEnumeration) b1;
		ei = e.getEnumerators();
		assertEquals(1, ei.length);
	}

	private static final String[] testIsSameAnonymousType_Bug193962_data = new String[] { //
			"""
					 // no header needed
					""", //
			"""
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
	public void testIsSameAnonymousType_Bug193962() throws DOMException {
		// struct
		IBinding tdAST = getBindingFromASTName("t_struct;", 8);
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

	private static final String[] testAnonymousUnion_Bug216791_data = new String[] { //
			"""
					 struct outer {
					    union {
					       int var1;
					    };
					 };
					""", //
			"""
					 #include "header.h"
					 void test() {
					    struct outer x;
					    x.var1=1;
					 }
					""" };

	@Test
	public void testAnonymousUnion_Bug216791() throws DOMException {
		// struct
		IBinding b = getBindingFromASTName("var1=", 4);
		assertTrue(b instanceof IField);
		IField f = (IField) b;
		IScope outer = f.getCompositeTypeOwner().getScope();
		assertTrue(outer instanceof ICCompositeTypeScope);
		assertEquals("outer", outer.getScopeName().toString());
	}

	private static final String[] testAnonymousStruct_Bug216791_data = new String[] { //
			"""
					 union outer {
					    struct {
					       int var1;
					    };
					 };
					""", //
			"""
					 #include "header.h"
					 void test() {
					    union outer x;
					    x.var1=1;
					 }
					""" };

	@Test
	public void testAnonymousStruct_Bug216791() throws DOMException {
		// struct
		IBinding b = getBindingFromASTName("var1=", 4);
		assertTrue(b instanceof IField);
		IField f = (IField) b;
		IScope outer = f.getCompositeTypeOwner().getScope();
		assertTrue(outer instanceof ICCompositeTypeScope);
		assertEquals("outer", outer.getScopeName().toString());
	}

	private static final String[] testKRStyleFunction_Bug216791_data = new String[] { //
			"""
					 int myFunc();
					""", //
			"""
					 int myFunc(var)
					 int var;
					 {
					   return var;
					 }
					 int main(void) {
					    return myFunc(0);
					 }
					""" };

	@Test
	public void testKRStyleFunction_Bug216791() throws DOMException {
		// struct
		IBinding b = getBindingFromASTName("myFunc(", 6);
		assertTrue(b instanceof IFunction);
		IFunction f = (IFunction) b;
		IParameter[] params = f.getParameters();
		assertEquals(1, params.length);
		assertTrue(params[0].getType() instanceof IBasicType);
		assertEquals(IBasicType.Kind.eInt, ((IBasicType) params[0].getType()).getKind());
	}

	private static final String[] testOpaqueStruct_Bug262719_data = new String[] { //
			"""
						typedef struct S S;
						void setValue(S *pSelf, int value);
					""", //
			"""
						struct S {
							int value;
						};
						void setValue(S *pSelf, int value) {
							pSelf->value = value;
						}
					""" };

	@Test
	public void testOpaqueStruct_Bug262719() throws Exception {
		IBinding b = getBindingFromASTName("value =", 5);
		assertTrue(b instanceof IField);
	}

	private static final String[] testFunctionsWithManyParameters_Bug319186_data = new String[] { //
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
	public void testFunctionsWithManyParameters_Bug319186() throws Exception {
		getBindingFromASTName("f255", 0);
		getBindingFromASTName("f256", 0);
	}

	private static final String[] testDesignatedInitializer_Bug210019_data = new String[] { //
			"""
						struct B {
							float f;
						};
					""", //
			"""
						struct B b = {
								.f = 3.1
						};
					""" };

	@Test
	public void testDesignatedInitializer_Bug210019() throws Exception {
		IField f = getBindingFromASTName("f", 0);
	}

	private static final String[] testBug394151_data = new String[] { //
			"""
						struct S {
						   int data;
						};
					""", //
			"""
						void test(void (*f)(void*)) {
							struct S *i;
							f(&i->data);
						}
					""" };

	@Test
	public void testBug394151() throws Exception {
		IParameter f = getBindingFromASTName("f(", 1);
	}
}
