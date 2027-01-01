/*******************************************************************************
 * Copyright (c) 2014 Institute for Software, HSR Hochschule fuer Technik
 * Rapperswil, University of applied sciences.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Thomas Corbat (IFS) - Initial API and implementation
 *******************************************************************************/

package org.eclipse.cdt.core.parser.tests.ast2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.cdt.core.dom.ast.ASTVisitor;
import org.eclipse.cdt.core.dom.ast.IASTArrayModifier;
import org.eclipse.cdt.core.dom.ast.IASTAttribute;
import org.eclipse.cdt.core.dom.ast.IASTAttributeOwner;
import org.eclipse.cdt.core.dom.ast.IASTAttributeSpecifier;
import org.eclipse.cdt.core.dom.ast.IASTCaseStatement;
import org.eclipse.cdt.core.dom.ast.IASTCompoundStatement;
import org.eclipse.cdt.core.dom.ast.IASTDeclarator;
import org.eclipse.cdt.core.dom.ast.IASTDefaultStatement;
import org.eclipse.cdt.core.dom.ast.IASTEnumerationSpecifier.IASTEnumerator;
import org.eclipse.cdt.core.dom.ast.IASTExpressionStatement;
import org.eclipse.cdt.core.dom.ast.IASTFunctionDeclarator;
import org.eclipse.cdt.core.dom.ast.IASTLabelStatement;
import org.eclipse.cdt.core.dom.ast.IASTNode;
import org.eclipse.cdt.core.dom.ast.IASTPointerOperator;
import org.eclipse.cdt.core.dom.ast.IASTReturnStatement;
import org.eclipse.cdt.core.dom.ast.IASTSimpleDeclaration;
import org.eclipse.cdt.core.dom.ast.IASTToken;
import org.eclipse.cdt.core.dom.ast.IASTTokenList;
import org.eclipse.cdt.core.dom.ast.IASTTranslationUnit;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTAliasDeclaration;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTAttribute;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTCompositeTypeSpecifier;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTDeclarator;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTElaboratedTypeSpecifier;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTEnumerationSpecifier;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTFunctionDeclarator;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTFunctionDefinition;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTIfStatement;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTNamespaceDefinition;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTParameterDeclaration;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTReferenceOperator;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTSimpleDeclSpecifier;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTTryBlockStatement;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTUsingDirective;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPASTWhileStatement;
import org.eclipse.cdt.core.parser.IToken;
import org.eclipse.cdt.core.parser.ParserLanguage;
import org.eclipse.cdt.internal.core.dom.parser.ASTNode;
import org.eclipse.cdt.internal.core.dom.parser.ASTTokenList;
import org.junit.jupiter.api.Test;

public class AST2CPPAttributeTests extends AST2TestBase {

	private IASTTranslationUnit parseAndCheckBindings() throws Exception {
		String code = getAboveComment();
		return parseAndCheckBindings(code, ParserLanguage.CPP);
	}

	private final class TokenPositionCheckVisitor extends ASTVisitor {
		{
			shouldVisitTokens = true;
		}
		int offset;
		String[] tokenImages;
		int index = 0;

		private TokenPositionCheckVisitor(int startOffset, String[] tokenImages) {
			this.offset = startOffset;
			this.tokenImages = tokenImages;
		}

		@Override
		public int visit(IASTToken token) {
			if (token instanceof ASTTokenList) {
				return ASTVisitor.PROCESS_CONTINUE;
			}
			IToken location;
			if (token instanceof ASTNode) {
				ASTNode node = (ASTNode) token;
				assertEquals(offset, node.getOffset());
				assertEquals(tokenImages[index++], String.valueOf(token.getTokenCharImage()));
				offset += node.getLength();
			}
			return ASTVisitor.PROCESS_CONTINUE;
		}
	}

	private class AttributeNodeFinder extends ASTVisitor {
		{
			shouldVisitAttributes = true;
		}

		private List<IASTAttributeSpecifier> specifiers = new ArrayList<>();

		public List<IASTAttributeSpecifier> getAttributes() {
			return specifiers;
		}

		@Override
		public int visit(IASTAttributeSpecifier specifier) {
			specifiers.add(specifier);
			return PROCESS_CONTINUE;
		}
	}

	private List<IASTAttributeSpecifier> getAttributeSpecifiers(IASTTranslationUnit tu) {
		AttributeNodeFinder attributeFinder = new AttributeNodeFinder();
		tu.accept(attributeFinder);
		List<IASTAttributeSpecifier> specifiers = attributeFinder.getAttributes();
		return specifiers;
	}

	private IASTAttribute[] getAttributes() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		assertEquals(1, specifiers.size());
		IASTAttributeSpecifier specifier = specifiers.get(0);
		return specifier.getAttributes();
	}

	private void checkAttributeRelations(List<IASTAttributeSpecifier> specifiers,
			Class<? extends IASTAttributeOwner>... parentType) {
		assertEquals(parentType.length, specifiers.size());
		for (int i = 0; i < specifiers.size(); i++) {
			IASTAttributeSpecifier specifier = specifiers.get(i);
			IASTNode attributeParent = specifier.getParent();
			IASTAttributeOwner owner = assertInstance(attributeParent, parentType[i]);
			IASTAttributeSpecifier[] ownerAttributes = owner.getAttributeSpecifiers();
			assertSame(specifier, ownerAttributes[0]);
		}
	}

	private static final String testAttributedLambda_data = """
				auto t = []() mutable throw(char const *) [[attr]] { throw "exception"; };
			""";

	@Test
	public void testAttributedLambda() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTFunctionDeclarator.class);
	}

	private static final String testAttributedNewArrayExpression_data = """
				int * arr = new int[1][[attr]]{2};
			""";

	@Test
	public void testAttributedNewArrayExpression() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTArrayModifier.class);
	}

	private static final String testAttributedMultidimensionalNewArrayExpression_data = """
				int (* matrix) = new int[2][[attr1]][2][[attr2]];
			""";

	@Test
	public void testAttributedMultidimensionalNewArrayExpression() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		checkAttributeRelations(specifiers, IASTArrayModifier.class, IASTArrayModifier.class);
		IASTAttributeSpecifier arrayModifierAttribute1 = specifiers.get(0);
		IASTNode arrayModifier1 = arrayModifierAttribute1.getParent();
		IASTAttributeSpecifier arrayModifierAttribute2 = specifiers.get(1);
		IASTNode arrayModifier2 = arrayModifierAttribute2.getParent();
		assertNotSame(arrayModifier1, arrayModifier2);
	}

	private static final String testAttributeInLabeledStatement_data = """
				void foo() {
				  [[attr]] label:;
				}
			""";

	@Test
	public void testAttributeInLabeledStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTLabelStatement.class);
	}

	private static final String testAttributedSwitchLabels_data = """
				void foo(int i) {
				  switch(i) {
				    [[case_attr]] case 42:
				    [[default_attr]] default:
				    ;
				  }
				}
			""";

	@Test
	public void testAttributedSwitchLabels() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTCaseStatement.class, IASTDefaultStatement.class);
	}

	private static final String testAttributedExpressionStatement_data = """
				void foo() {
				  int i{0};
				  [[attr]] i++;
				}
			""";

	@Test
	public void testAttributedExpressionStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTExpressionStatement.class);
	}

	private static final String testAttributedCompoundStatement_data = """
				void foo() {
				  [[attr]] {}
				}
			""";

	@Test
	public void testAttributedCompoundStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTCompoundStatement.class);
	}

	private static final String testAttributedSelectionStatement_data = """
				void foo() {
				  [[attr]] if(false);
				}
			""";

	@Test
	public void testAttributedSelectionStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTIfStatement.class);
	}

	private static final String testAttributedIterationStatement_data = """
				void foo() {
				  [[attr]] while(false);
				}
			""";

	@Test
	public void testAttributedIterationStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTWhileStatement.class);
	}

	private static final String testAttributedJumpStatement_data = """
				void foo() {
				  [[attr]] return;
			 }
			""";

	@Test
	public void testAttributedJumpStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTReturnStatement.class);
	}

	private static final String testAttributedTryBlockStatement_data = """
				void foo() {
				  [[attr]] try{} catch(...) {}
				}
			""";

	@Test
	public void testAttributedTryBlockStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTTryBlockStatement.class);
	}

	private static final String testAttributedConditionWithInitializer_data = """
				void foo() {
				  if([[attr]]int i{0});
				}
			""";

	@Test
	public void testAttributedConditionWithInitializer() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testAttributedForRangeDeclaration_data = """
				void foo() {
				  int a[1]{0};
				  for([[attr]]auto i : a){}
				}
			""";

	@Test
	public void testAttributedForRangeDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testAttributedAliasDeclaration_data = """
				using number [[attr]] = int;
			""";

	@Test
	public void testAttributedAliasDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTAliasDeclaration.class);
	}

	private static final String testAttributedEnumDeclaration_data = """
				enum [[attr]] e {};
			""";

	@Test
	public void testAttributedEnumDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTEnumerationSpecifier.class);
	}

	private static final String testAttributedUsingDirective_data = """
				namespace NS{}
				[[attr]] using namespace NS;
			""";

	@Test
	public void testAttributedUsingDirective() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTUsingDirective.class);
	}

	private static final String testTrailingNoreturnFunctionDefinition_data = """
				void foo() throw(char const *) [[noreturn]] -> void {
				  throw "exception";
				}
			""";

	@Test
	public void testTrailingNoreturnFunctionDefinition() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDeclarator.class);
	}

	private static final String testLeadingNoreturnFunctionDefinition_data = """
				[[noreturn]] void foo() throw(char const *) {
				  throw "exception";
				}
			""";

	@Test
	public void testLeadingNoreturnFunctionDefinition() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDefinition.class);
	}

	private static final String testTrailingNoReturnFunctionDeclaration_data = """
				void foo() throw(char const *) [[noreturn]];
			""";

	@Test
	public void testTrailingNoReturnFunctionDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDeclarator.class);
	}

	private static final String testLeadingNoReturnFunctionDeclaration_data = """
				[[noreturn]] void foo() throw(char const *);
			""";

	@Test
	public void testLeadingNoReturnFunctionDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testAttributedClass_data = """
				class [[attr]] C{};
			""";

	@Test
	public void testAttributedClass() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTCompositeTypeSpecifier.class);
	}

	private static final String testAttributedExceptionDeclaration_data = """
				void f() { try { } catch ([[attr]] int& id) {} }
			""";

	@Test
	public void testAttributedExceptionDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testAttributedElaboratedTypeSpecifier_data = """
				struct [[attr]] S;
			""";

	@Test
	public void testAttributedElaboratedTypeSpecifier() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTElaboratedTypeSpecifier.class);
	}

	private static final String testAttributedDeclSpecifier_data = """
				static int [[int_attr]] v;
			""";

	@Test
	public void testAttributedDeclSpecifier() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTSimpleDeclSpecifier.class);
	}

	private static final String testAttributeAutoDeclSpecifer_data = """
			auto [[maybe_unused]] variable;
			""";

	@Test
	public void testAttributeAutoDeclSpecifer() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTSimpleDeclSpecifier.class);
	}

	private static final String testAttributedTypeSpecifier_data = """
				const volatile unsigned long int [[attr]] cvuli;
			""";

	@Test
	public void testAttributedTypeSpecifier() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTSimpleDeclSpecifier.class);
	}

	private static final String testAttributedPtrOperators_data = """
				int * [[pointer_attribute]] * [[pointer_attribute]] ipp;
			""";

	@Test
	public void testAttributedPtrOperators() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		checkAttributeRelations(specifiers, IASTPointerOperator.class, IASTPointerOperator.class);
		IASTAttributeSpecifier pointerAttribute1 = specifiers.get(0);
		IASTNode pointer1 = pointerAttribute1.getParent();
		IASTAttributeSpecifier pointerAttribute2 = specifiers.get(1);
		IASTNode pointer2 = pointerAttribute2.getParent();
		assertNotSame(pointer1, pointer2);
	}

	private static final String testAttributedRefOperator_data = """
				int & [[ref_attribute]] iRef;
			""";

	@Test
	public void testAttributedRefOperator() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTReferenceOperator.class);
	}

	private static final String testAttributedRvalueRefOperator_data = """
				int && [[rvalue_ref_attribute]] iRvalueRef;
			""";

	@Test
	public void testAttributedRvalueRefOperator() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTReferenceOperator.class);
	}

	private static final String testAttributedFunctionDeclaration_data = """
				void foo() [[function_attr]];
			""";

	@Test
	public void testAttributedFunctionDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDeclarator.class);
	}

	private static final String testAttributedDeclarator_data = """
				int ipp [[declarator_attr]];
			""";

	@Test
	public void testAttributedDeclarator() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTDeclarator.class);
	}

	private static final String testAttributedArrayDeclarator_data = """
				int iArr[5] [[arr_attr]];
			""";

	@Test
	public void testAttributedArrayDeclarator() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTArrayModifier.class);
	}

	private static final String testAttributedSimpleDeclaration_data = """
				[[attr]] int i;
			""";

	@Test
	public void testAttributedSimpleDeclaration() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testAttributedFunctionDefinition_data = """
				[[attr]] void bar(){}
			""";

	@Test
	public void testAttributedFunctionDefinition() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDefinition.class);
	}

	private static final String testDeletedCtor_data = """
				struct S {
				  [[ctor_attr]] S() = delete;
				};
			""";

	@Test
	public void testDeletedCtor() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDefinition.class);
	}

	private static final String testDefaultedDtor_data = """
				struct S {
				  [[dtor_attr]] ~S() = default;
				};
			""";

	@Test
	public void testDefaultedDtor() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDefinition.class);
	}

	private static final String testAttributedSimpleDeclarationInStatement_data = """
				void bar() {
				  [[attr]] int i;
				}
			""";

	@Test
	public void testAttributedSimpleDeclarationInStatement() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTSimpleDeclaration.class);
	}

	private static final String testEmptyAttributeSpecifier_data = """
				[[]] int i;
			""";

	@Test
	public void testEmptyAttributeSpecifier() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(IASTAttribute.EMPTY_ATTRIBUTE_ARRAY, attributes);
	}

	private static final String testMultipleSequentialAttributeSpecifiers_data = """
				[[attr]] [[attr2]] [[attr3]] int i;
			""";

	@Test
	public void testMultipleSequentialAttributeSpecifiers() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings();
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		assertEquals(3, specifiers.size());
		IASTAttributeSpecifier simpleDeclarationAttribute1 = specifiers.get(0);
		IASTNode parent1 = simpleDeclarationAttribute1.getParent();
		assertInstance(parent1, IASTSimpleDeclaration.class);
		IASTAttributeSpecifier simpleDeclarationAttribute2 = specifiers.get(1);
		IASTNode parent2 = simpleDeclarationAttribute2.getParent();
		assertInstance(parent2, IASTSimpleDeclaration.class);
		IASTAttributeSpecifier simpleDeclarationAttribute3 = specifiers.get(2);
		IASTNode parent3 = simpleDeclarationAttribute3.getParent();
		assertInstance(parent3, IASTSimpleDeclaration.class);
		assertSame(parent1, parent2);
		assertSame(parent1, parent3);
	}

	private static final String testMultipleAttributes_data = """
				[[attr1, attr2]] int i;
			""";

	@Test
	public void testMultipleAttributes() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(2, attributes.length);
		IASTAttribute attr1 = attributes[0];
		assertEquals("attr1", String.valueOf(attr1.getName()));
		IASTAttribute attr2 = attributes[1];
		assertEquals("attr2", String.valueOf(attr2.getName()));
	}

	private static final String testPackExpansionAttribute_data = """
				[[attribute ...]] int i;
			""";

	@Test
	public void testPackExpansionAttribute() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(1, attributes.length);
		IASTAttribute attribute = attributes[0];
		assertInstance(attribute, ICPPASTAttribute.class);
		assertTrue(((ICPPASTAttribute) attribute).hasPackExpansion());
	}

	private static final String testScopedAttribute_data = """
				[[scope::attribute]] int i;
			""";

	@Test
	public void testScopedAttribute() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(1, attributes.length);
		IASTAttribute scopedAttribute = attributes[0];
		assertInstance(scopedAttribute, ICPPASTAttribute.class);
		assertEquals("scope", String.valueOf(((ICPPASTAttribute) scopedAttribute).getScope()));
		assertEquals("attribute", String.valueOf(scopedAttribute.getName()));
	}

	private static final String testAttributeWithEmptyArgument_data = """
				[[attr()]] int i;
			""";

	@Test
	public void testAttributeWithEmptyArgument() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(1, attributes.length);
		IASTAttribute attribute = attributes[0];
		IASTToken argument = attribute.getArgumentClause();
		IASTTokenList tokenList = assertInstance(argument, IASTTokenList.class);
		assertEquals(IASTToken.EMPTY_TOKEN_ARRAY, tokenList.getTokens());
	}

	private static final String testAttributeWithBalancedArgument_data = """
				[[attr(this(is){[my]}(argument[with]{some},parentheses))]] int i;
			""";

	@Test
	public void testAttributeWithBalancedArgument() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(1, attributes.length);
		IASTAttribute attribute = attributes[0];
		IASTToken argumentClause = attribute.getArgumentClause();
		final int startOffset = 8;
		final String[] tokenImages = new String[] { "this", "(", "is", ")", "{", "[", "my", "]", "}", "(", "argument",
				"[", "with", "]", "{", "some", "}", ",", "parentheses", ")" };
		argumentClause.accept(new TokenPositionCheckVisitor(startOffset, tokenImages));
	}

	private static final String testAttributeWithKeywordArgument_data = """
				[[attr(class)]] int i;
			""";

	@Test
	public void testAttributeWithKeywordArgument() throws Exception {
		IASTAttribute[] attributes = getAttributes();
		assertEquals(1, attributes.length);
		IASTAttribute attribute = attributes[0];
		IASTToken argument = attribute.getArgumentClause();
		IASTTokenList tokenList = assertInstance(argument, IASTTokenList.class);
		IASTToken[] argumentTokens = tokenList.getTokens();
		assertEquals(1, argumentTokens.length);
		IASTToken classToken = argumentTokens[0];
		assertEquals("class", String.valueOf(classToken.getTokenCharImage()));
	}

	private static final String testGCCAttributedStruct_data = """
				struct S __attribute__((__packed__)) {};
			""";

	@Test
	public void testGCCAttributedStruct() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTCompositeTypeSpecifier.class);
	}

	private static final String testGCCAttributedVariableDeclarator_bug391572_data = """
				int a __attribute__ ((aligned ((64))));
			""";

	@Test
	public void testGCCAttributedVariableDeclarator_bug391572() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTDeclarator.class);
	}

	private static final String testEmptyGCCAttribute_data = """
				int a __attribute__ (());
			""";

	@Test
	public void testEmptyGCCAttribute() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTDeclarator.class);
	}

	private static final String testGCCAttributeAfterOverride_bug413615_data = """
				struct S {
				  void foo() override __attribute__((attr));
				};
			""";

	@Test
	public void testGCCAttributeAfterOverride_bug413615() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTFunctionDeclarator.class);
	}

	private static final String testAttributedEnumerator_Bug535269_data = """
				enum E {
					value1 [[attr1]], value2 [[attr2]] = 1
				};
			""";

	@Test
	public void testAttributedEnumerator_Bug535269() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), IASTEnumerator.class, IASTEnumerator.class);
	}

	private static final String testAttributedFunctionParameter_Bug535275_data = """
			void f([[attr1]] int [[attr2]] p) {
			}
			""";

	@Test
	public void testAttributedFunctionParameter_Bug535275() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTParameterDeclaration.class,
				ICPPASTSimpleDeclSpecifier.class);
	}

	private static final String testAttributedNamedNamespace_Bug535274_data = """
			namespace [[attr]] NS {}
			""";

	@Test
	public void testAttributedNamedNamespace_Bug535274() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTNamespaceDefinition.class);
	}

	private static final String testAttributedUnnamedNamespace_Bug535274_data = """
			namespace [[attr]] {}
			""";

	@Test
	public void testAttributedUnnamedNamespace_Bug535274() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTNamespaceDefinition.class);
	}

	private static final String testGnuAndCppMixedAttributedNamedNamespace_Bug535274_data = """
			namespace NS __attribute__((__visibility__("default"))) {}
			""";

	@Test
	public void testGnuAndCppMixedAttributedNamedNamespace_Bug535274() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		checkAttributeRelations(getAttributeSpecifiers(tu), ICPPASTNamespaceDefinition.class);
	}

	private static final String testMixedAttributeSpecifiers_data = """
				[[attr]] __attribute__((__visibility__("default"))) [[attr2]] __attribute__((__section__(".foo"))) int i;
			""";

	@Test
	public void testMixedAttributeSpecifiers() throws Exception {
		IASTTranslationUnit tu = parseAndCheckBindings(getAboveComment(), ParserLanguage.CPP, ScannerKind.GNU);
		List<IASTAttributeSpecifier> specifiers = getAttributeSpecifiers(tu);
		assertEquals(4, specifiers.size());
		IASTAttributeSpecifier simpleDeclarationAttribute1 = specifiers.get(0);
		IASTNode parent1 = simpleDeclarationAttribute1.getParent();
		assertInstance(parent1, IASTSimpleDeclaration.class);
		IASTAttributeSpecifier simpleDeclarationAttribute2 = specifiers.get(1);
		IASTNode parent2 = simpleDeclarationAttribute2.getParent();
		assertInstance(parent2, IASTSimpleDeclaration.class);
		IASTAttributeSpecifier simpleDeclarationAttribute3 = specifiers.get(2);
		IASTNode parent3 = simpleDeclarationAttribute3.getParent();
		assertInstance(parent3, IASTSimpleDeclaration.class);
		IASTAttributeSpecifier simpleDeclarationAttribute4 = specifiers.get(3);
		IASTNode parent4 = simpleDeclarationAttribute4.getParent();
		assertInstance(parent4, IASTSimpleDeclaration.class);
		assertSame(parent1, parent2);
		assertSame(parent1, parent3);
		assertSame(parent1, parent4);
	}
}
