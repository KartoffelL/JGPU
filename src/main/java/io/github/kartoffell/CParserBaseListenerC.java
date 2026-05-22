package io.github.kartoffell;

// Generated from CParser.g4 by ANTLR 4.13.2

import antlr.CParser;
import antlr.CParserBaseListener;
import io.github.kartoffell.objs.ClassFile;
import io.github.kartoffell.objs.EnumFile;
import io.github.kartoffell.objs.InterfaceFile;
import io.github.kartoffell.objs.JavaClass;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;


@SuppressWarnings("CheckReturnValue")
public class CParserBaseListenerC extends CParserBaseListener {



//
//	public CParserBaseListenerC(CommonTokenStream tokens) {
//		this.tokens = tokens;
//	}
//
//	private List<JavaClass<?>> files = new ArrayList<>();
//	private final CommonTokenStream tokens;
//	InterfaceFile typeSafeIntWrapper = InterfaceFile.of("generated", "IVal");
//	ClassFile main = ClassFile.of("generated", "Library");
//	{
//		typeSafeIntWrapper.getFunctionDeclarations().add(InterfaceFile.FUNCTION_DECL.of("value", InterfaceFile.MEMBER.of("int"), null, null));
//		typeSafeIntWrapper.getTypeParameters().add("T");
//		files.add(new JavaClass<>(typeSafeIntWrapper));
//
//		files.add(new JavaClass<>(main));
//
//		var test = new ClassFile("generated", "test");
//		test.getFunctionDeclarations().add(ClassFile.FUNCTION.of("value", InterfaceFile.MEMBER.of("void"), null, null));
//		files.add(new JavaClass<>(test));
//	}
//
//	public List<JavaClass<?>> getFiles() {
//		return files;
//	}
//
//	private String getDoc(ParserRuleContext ctx) {
//
//		int tokenIndex = ctx.getStart().getTokenIndex();
//
//		List<Token> hidden =
//				tokens.getHiddenTokensToLeft(tokenIndex);
//
//		if (hidden == null)
//			return null;
//
//		StringBuilder doc = new StringBuilder();
//
//		for (Token t : hidden) {
//
//			String text = t.getText();
//
//			if (text.startsWith("/*")) {
//				doc.append(text, 2, text.length()-2).append("\n");
//			} else if(text.startsWith("//")) {
//				doc.append(text.substring(2)).append("\n");
//			}
//		}
//
//		return doc.toString();
//	}
//
////	private boolean isTypedef(CParser.DeclarationContext ctx) {
////
////		if (ctx.declarationSpecifiers() == null) return false;
////
////		for (CParser.DeclarationSpecifierContext s :
////				ctx.declarationSpecifiers().declarationSpecifier()) {
////
////			if (s.storageClassSpecifier() != null &&
////					"typedef".equals(s.storageClassSpecifier().getText())) {
////				return true;
////			}
////		}
////		return false;
////	}
//
////	@Override
////	public void exitDeclaration(CParser.DeclarationContext ctx) {
////
////		if (isTypedef(ctx)) {
////			if (ctx.initDeclaratorList() != null) {
////				for (CParser.InitDeclaratorContext d :
////						ctx.initDeclaratorList().initDeclarator()) {
////
//
//	////					System.out.println("typedef: " +
//////							d.declarator().getText());
////				}
////			}
////		}
////	}
//
//	private final List<InterfaceFile.MEMBER> member_collector = new ArrayList<>();
//
//	private final List<InterfaceFile.MEMBER> parameter_collector = new ArrayList<>();
//
//	@Override
//	public void exitParameterDeclaration(CParser.ParameterDeclarationContext ctx) {
//		parameter_collector.add(new InterfaceFile.MEMBER(null, ctx.getStop().getText()));
//	}
//
//	@Override
//	public void exitMemberDeclaration(CParser.MemberDeclarationContext ctx) {
//		IO.println("MEMBER " + ctx.getText());
////		member_collector.add(new InterfaceFile.MEMBER(null, ctx.getStop().getText()));
//	}
//
//    @Override
//    public void enterDeclaration(CParser.DeclarationContext ctx) {
//        parameter_collector.clear();
//    }
//
//    @Override
//	public void exitDeclaration(CParser.DeclarationContext ctx) {
//		IO.println(ctx.getText());
//		if (ctx.declarationSpecifiers() == null) return;
//
//		String specs = ctx.declarationSpecifiers().getText();
//
//		// --- function ---
//		if (ctx.initDeclaratorList() != null) {
//			for (var init : ctx.initDeclaratorList().initDeclarator()) {
//				var decl = init.declarator();
//				var direct = decl.directDeclarator();
//
//				if (direct.parameterTypeList() != null) {
//                    IO.println("FUNCTION " + direct.getText());
//                    for (CParser.ParameterTypeListContext parameterTypeListContext : direct.parameterTypeList()) {
//                        IO.println(parameterTypeListContext.getText());
//                    }
////                    if(direct.parameterTypeList().size() != parameter_collector.size())
////                        throw new IllegalStateException("Parameter name and type size mismatch! " + parameter_collector.size() + " " + direct.parameterTypeList().size());
//
//				}
//			}
//		}
//	}
//
//	// --------------------------------------------------------
//	// structs / unions
//	// --------------------------------------------------------
//
//	@Override
//	public void exitStructOrUnionSpecifier(
//			CParser.StructOrUnionSpecifierContext ctx) {
//
//		String kind = ctx.structOrUnion().getText();
//
//		if (ctx.Identifier() != null) {
////			System.out.println(kind + ": " +
////					ctx.Identifier().getText());
//		} else {
////			System.out.println(kind + ": <anonymous>");//Ignore
//		}
//	}
//
//	@Override
//	public void exitMemberDeclarator(CParser.MemberDeclaratorContext ctx) {
//		super.exitMemberDeclarator(ctx);
////		IO.println(ctx.getText());
//	}
//
//	// --------------------------------------------------------
//	// function definitions
//	// --------------------------------------------------------
//
////	@Override
////	public void exitFunctionDefinition(
////			CParser.FunctionDefinitionContext ctx) {
////
////		String name = ctx.declarator().getText();
////		IO.println(ctx.getText());
////		System.out.println("function definition: " + name);
////	}
//
//
//	// --------------------------------------------------------
//	// enums
//	// --------------------------------------------------------
//
//	@Override
//	public void exitEnumSpecifier(CParser.EnumSpecifierContext ctx) {
//
//		if (ctx.Identifier() != null) {
////			System.out.println("enum: " +
////					ctx.Identifier().getText());
//			var en = new EnumFile("generated.enums", ctx.Identifier().getText());
//			en.getMembers().addAll(enum_members_collector);
//			en.getFields().add(new InterfaceFile.MEMBER("int", "value"));
//			en.getFunctionDeclarations().add(ClassFile.FUNCTION.of("value", "int", new String[]{"public"}, null, null,
//					(a, b)->{
//						a.println("return this.value;");
//					}
//			));
////			test.getBody().getSubClasses().add(en);
//			en.getInterfaces().put(typeSafeIntWrapper, List.of(en.getName())); //Resolve type declaration as own type
//			files.add(new JavaClass<>(en));
//		} else {
////			System.out.println("enum: <anonymous>"); //Ignore
//		}
//		enum_members_collector.clear();
//	}
//	private final List<EnumFile.ENUM_MEMBER> enum_members_collector = new ArrayList<>();
//
//	@Override
//	public void exitEnumerator(CParser.EnumeratorContext ctx) {
//		String doc = getDoc(ctx);
//		var r = new EnumFile.ENUM_MEMBER(ctx.enumerationConstant().getText(), ctx.constantExpression().getText());
//		r.setDocumentation(doc);
//		enum_members_collector.add(r);
//	}
}

