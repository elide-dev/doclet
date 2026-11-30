/*
 * Copyright (c) 2026 Elide Technologies, Inc.
 * SPDX-License-Identifier: Apache-2.0 OR MIT
 */

package dev.elide.apidocs.doclet;

import dev.elide.apidocs.model.Api.Token;
import dev.elide.apidocs.model.Api.TokenKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.UnionType;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.Elements;

/**
 * Signature tokens: types, annotations and type parameters as token lists whose type names carry
 * their targets, so a page links every type without parsing. Adjacent punctuation merges into one
 * token.
 */
final class Tokens {
  private final Linker linker;
  private final Elements elements;
  private final Report report;
  private final AnnotationPolicy policy;
  private final String nullnessScope;
  private final List<Token> out = new ArrayList<>();

  private Tokens(
      Linker linker,
      Elements elements,
      Report report,
      AnnotationPolicy policy,
      String nullnessScope) {
    this.linker = linker;
    this.elements = elements;
    this.report = report;
    this.policy = policy;
    this.nullnessScope = nullnessScope;
  }

  /** A token list builder. */
  static Tokens builder(
      Linker linker,
      Elements elements,
      Report report,
      AnnotationPolicy policy,
      String nullnessScope) {
    return new Tokens(linker, elements, report, policy, nullnessScope);
  }

  List<Token> build() {
    return List.copyOf(out);
  }

  Tokens keyword(String text) {
    return add(Token.of(TokenKind.KEYWORD, text));
  }

  Tokens name(String text) {
    return add(Token.of(TokenKind.NAME, text));
  }

  Tokens param(String text) {
    return add(Token.of(TokenKind.PARAM, text));
  }

  Tokens literal(String text) {
    return add(Token.of(TokenKind.LITERAL, text));
  }

  Tokens punct(String text) {
    return add(Token.of(TokenKind.PUNCT, text));
  }

  Tokens all(List<Token> tokens) {
    tokens.forEach(this::add);
    return this;
  }

  private Tokens add(Token token) {
    if (token.kind() == TokenKind.PUNCT
        && !out.isEmpty()
        && out.getLast().kind() == TokenKind.PUNCT
        && token.nullnessSource() == null
        && out.getLast().nullnessSource() == null) {
      out.set(out.size() - 1, Token.of(TokenKind.PUNCT, out.getLast().text() + token.text()));
    } else {
      out.add(token);
    }
    return this;
  }

  /** A reference to a type by its declaration, shown as its name inside its package. */
  Tokens typeName(TypeElement type) {
    return typeName(type, linker.typeName(type), null);
  }

  private Tokens typeName(TypeElement type, String name, String source) {
    var ref = linker.ref(type, null);
    return add(new Token(TokenKind.TYPE, name, ref.id(), ref.url(), null, source));
  }

  /** A type use: documented type annotations, the type and its arguments. */
  Tokens type(TypeMirror type) {
    return type(type, false, true);
  }

  /** Render nested defaults when the root's nullness is modeled separately or intrinsic. */
  Tokens typeWithNestedDefaults(TypeMirror type) {
    return typeWithNestedDefaults(type, false);
  }

  Tokens typeWithNestedDefaults(TypeMirror type, boolean varargs) {
    return type(type, varargs, false);
  }

  private Tokens type(TypeMirror type, boolean varargs, boolean defaultRoot) {
    var source =
        defaultRoot && nullnessScope != null
            ? NullnessRules.resolve(type, null, nullnessScope, false).source()
            : null;
    if (type.getKind() != TypeKind.ARRAY && !(type instanceof DeclaredType)) {
      annotations(type.getAnnotationMirrors(), " ");
    }
    switch (type.getKind()) {
      case DECLARED, ERROR -> {
        var declared = (DeclaredType) type;
        var element = (TypeElement) declared.asElement();
        var enclosing = declared.getEnclosingType();
        boolean qualified =
            element.getEnclosingElement() instanceof TypeElement
                && type.getAnnotationMirrors().stream().anyMatch(policy::visible);
        if (enclosing instanceof DeclaredType outer
            && (qualified
                || !outer.getTypeArguments().isEmpty()
                || outer.getAnnotationMirrors().stream().anyMatch(policy::visible)
                || outer.getEnclosingType() instanceof DeclaredType)) {
          typeWithNestedDefaults(enclosing).punct(".");
          qualified = true;
        } else if (qualified) {
          typeName((TypeElement) element.getEnclosingElement()).punct(".");
        }
        annotations(type.getAnnotationMirrors(), " ");
        typeName(
            element,
            qualified ? element.getSimpleName().toString() : linker.typeName(element),
            source);
        var args = declared.getTypeArguments();
        if (!args.isEmpty()) {
          punct("<");
          join(args, ", ");
          punct(">");
        }
      }
      case ARRAY -> array(type, varargs, defaultRoot);
      case TYPEVAR ->
          add(
              new Token(
                  TokenKind.TYPE_PARAM,
                  ((TypeVariable) type).asElement().getSimpleName().toString(),
                  null,
                  null,
                  null,
                  source));
      case WILDCARD -> {
        var wildcard = (WildcardType) type;
        punct("?");
        if (wildcard.getExtendsBound() != null) {
          punct(" ").keyword("extends").punct(" ").type(wildcard.getExtendsBound());
        } else if (wildcard.getSuperBound() != null) {
          punct(" ").keyword("super").punct(" ").type(wildcard.getSuperBound());
        }
      }
      case INTERSECTION -> join(((IntersectionType) type).getBounds(), " & ");
      case UNION -> join(((UnionType) type).getAlternatives(), " | ");
      case VOID -> keyword("void");
      default -> {
        if (type.getKind().isPrimitive()) {
          keyword(type.getKind().name().toLowerCase(java.util.Locale.ROOT));
        } else {
          report.error(
              (javax.lang.model.element.Element) null,
              "A type the model cannot represent (" + type.getKind() + "): " + type);
          add(Token.of(TokenKind.TYPE, type.toString()));
        }
      }
    }
    return this;
  }

  private void array(TypeMirror type, boolean varargs, boolean defaultRoot) {
    List<TypeMirror> dimensions = new ArrayList<>();
    while (type instanceof ArrayType array) {
      dimensions.add(type);
      type = array.getComponentType();
    }
    type(type);
    for (int i = 0; i < dimensions.size(); i++) {
      var dimension = dimensions.get(i);
      var mirrors = dimension.getAnnotationMirrors();
      if (mirrors.stream().anyMatch(policy::visible)) {
        punct(" ").annotations(mirrors, " ");
      }
      var source =
          nullnessScope != null && (i > 0 || defaultRoot)
              ? NullnessRules.resolve(dimension, null, nullnessScope, false).source()
              : null;
      add(
          new Token(
              TokenKind.PUNCT,
              varargs && i == dimensions.size() - 1 ? "..." : "[]",
              null,
              null,
              null,
              source));
    }
  }

  private void join(List<? extends TypeMirror> types, String separator) {
    for (int i = 0; i < types.size(); i++) {
      if (i > 0) {
        punct(separator);
      }
      type(types.get(i));
    }
  }

  /** Type parameters with their bounds: {@code <T extends Comparable<? super T>>}. */
  Tokens typeParams(List<? extends TypeParameterElement> params) {
    if (params.isEmpty()) {
      return this;
    }
    punct("<");
    for (int i = 0; i < params.size(); i++) {
      if (i > 0) {
        punct(", ");
      }
      var param = params.get(i);
      annotations(param.getAnnotationMirrors(), " ");
      add(Token.of(TokenKind.TYPE_PARAM, param.getSimpleName().toString()));
      var bounds = bounds(param);
      if (!bounds.isEmpty()) {
        punct(" ").keyword("extends").punct(" ");
        for (int b = 0; b < bounds.size(); b++) {
          if (b > 0) {
            punct(" & ");
          }
          type(bounds.get(b));
        }
      }
    }
    return punct(">");
  }

  /** A type parameter's bounds, without an implicit {@code Object}. */
  static List<? extends TypeMirror> bounds(TypeParameterElement param) {
    var bounds = param.getBounds();
    if (bounds.size() == 1
        && bounds.getFirst() instanceof DeclaredType declared
        && ((TypeElement) declared.asElement()).getQualifiedName().contentEquals("java.lang.Object")
        && declared.getAnnotationMirrors().isEmpty()) {
      return List.of();
    }
    return bounds;
  }

  /** The documented annotations of {@code mirrors}, each followed by {@code separator}. */
  Tokens annotations(List<? extends AnnotationMirror> mirrors, String separator) {
    for (var mirror : mirrors) {
      if (policy.visible(mirror)) {
        annotation(mirror);
        punct(separator);
      }
    }
    return this;
  }

  /**
   * One annotation with its explicit values: {@code @Deprecated(since = "2", forRemoval = true)}.
   */
  Tokens annotation(AnnotationMirror mirror) {
    var type = (TypeElement) mirror.getAnnotationType().asElement();
    var ref = linker.ref(type, null);
    add(
        new Token(
            TokenKind.ANNOTATION,
            "@" + linker.typeName(type),
            ref.id(),
            ref.url(),
            policy.label(mirror),
            null));
    Map<? extends ExecutableElement, ? extends AnnotationValue> values = mirror.getElementValues();
    if (values.isEmpty()) {
      return this;
    }
    punct("(");
    boolean first = true;
    for (var entry : values.entrySet()) {
      if (!first) {
        punct(", ");
      }
      first = false;
      var name = entry.getKey().getSimpleName().toString();
      if (!(values.size() == 1 && name.equals("value"))) {
        param(name).punct(" = ");
      }
      annotationValue(entry.getValue());
    }
    return punct(")");
  }

  Tokens annotationValue(AnnotationValue value) {
    return switch (value.getValue()) {
      case AnnotationMirror nested -> annotation(nested);
      case TypeMirror type -> type(type, false, false).punct(".").keyword("class");
      case VariableElement constant ->
          typeName((TypeElement) constant.getEnclosingElement())
              .punct(".")
              .name(constant.getSimpleName().toString());
      case List<?> entries -> {
        punct("{");
        for (int i = 0; i < entries.size(); i++) {
          if (i > 0) punct(", ");
          annotationValue((AnnotationValue) entries.get(i));
        }
        yield punct("}");
      }
      default -> literal(value.toString());
    };
  }

  /** Annotations present on a declaration; omit mirrors already rendered on its type. */
  List<List<Token>> annotationList(Element element, TypeMirror type) {
    if (element == null) return List.of();
    while (type instanceof ArrayType array) type = array.getComponentType();
    var typeAnnotations = type == null ? List.of() : type.getAnnotationMirrors();
    List<List<Token>> list = new ArrayList<>();
    for (var mirror : element.getAnnotationMirrors()) {
      if (policy.visible(mirror)
          && typeAnnotations.stream()
              .noneMatch(other -> other.toString().equals(mirror.toString()))) {
        list.add(builder(linker, elements, report, policy, null).annotation(mirror).build());
      }
    }
    return list;
  }

  List<List<Token>> annotationList(Element element) {
    return annotationList(element, null);
  }

  /**
   * A constant's value as a source literal, or {@code null} when it is not a compile-time constant.
   */
  String constant(VariableElement field) {
    var value = field.getConstantValue();
    return value == null ? null : elements.getConstantExpression(value);
  }
}
