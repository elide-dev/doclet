/*
 * Copyright (c) 2026 Elide Technologies, Inc.
 * SPDX-License-Identifier: Apache-2.0 OR MIT
 */

package dev.elide.apidocs.doclet;

import dev.elide.apidocs.model.Api.Nullness;
import java.util.EnumSet;
import javax.lang.model.AnnotatedConstruct;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;

/** Nullness defaults and their origins, following JSpecify's lexical scoping rules. */
final class NullnessRules {
  private static final String MARKED = "org.jspecify.annotations.NullMarked";
  private static final String UNMARKED = "org.jspecify.annotations.NullUnmarked";

  record Result(Nullness value, String source) {}

  static final Result UNKNOWN = new Result(null, null);

  private NullnessRules() {}

  static Nullness qualifier(AnnotationMirror mirror) {
    return switch (AnnotationPolicy.name(mirror)) {
      case "org.jspecify.annotations.Nullable",
          "org.jetbrains.annotations.Nullable",
          "androidx.annotation.Nullable",
          "android.annotation.Nullable",
          "javax.annotation.Nullable",
          "jakarta.annotation.Nullable",
          "org.eclipse.jdt.annotation.Nullable",
          "org.springframework.lang.Nullable",
          "org.checkerframework.checker.nullness.qual.Nullable",
          "edu.umd.cs.findbugs.annotations.CheckForNull",
          "javax.annotation.CheckForNull",
          "jakarta.annotation.CheckForNull" ->
          Nullness.NULLABLE;
      case "org.jspecify.annotations.NonNull",
          "org.jetbrains.annotations.NotNull",
          "androidx.annotation.NonNull",
          "android.annotation.NonNull",
          "org.eclipse.jdt.annotation.NonNull",
          "org.springframework.lang.NonNull",
          "lombok.NonNull",
          "org.checkerframework.checker.nullness.qual.NonNull",
          "edu.umd.cs.findbugs.annotations.NonNull" ->
          Nullness.NON_NULL;
      default -> null;
    };
  }

  private static void qualifiers(
      AnnotatedConstruct construct, EnumSet<Nullness> values, boolean declaration) {
    for (var mirror : construct.getAnnotationMirrors()) {
      if (declaration && AnnotationPolicy.name(mirror).startsWith("org.jspecify.annotations.")) {
        continue;
      }
      var qualifier = qualifier(mirror);
      if (qualifier != null) {
        values.add(qualifier);
      }
    }
  }

  static Result resolve(TypeMirror type, Element declaration, String scope, boolean recordEquals) {
    var kind = type.getKind();
    if (kind != TypeKind.DECLARED
        && kind != TypeKind.ARRAY
        && kind != TypeKind.TYPEVAR
        && kind != TypeKind.ERROR) {
      return UNKNOWN;
    }
    var explicit = EnumSet.noneOf(Nullness.class);
    qualifiers(type, explicit, false);
    if (declaration != null) {
      qualifiers(declaration, explicit, true);
    }
    if (explicit.size() == 1) {
      return new Result(explicit.iterator().next(), null);
    }
    if (recordEquals) {
      return new Result(Nullness.NULLABLE, "JSpecify’s rule for record equals(Object)");
    }
    if (scope == null) {
      return UNKNOWN;
    }
    if (type instanceof TypeVariable variable) {
      return boundedVariable((TypeParameterElement) variable.asElement());
    }
    return new Result(Nullness.NON_NULL, scope);
  }

  private static Result boundedVariable(TypeParameterElement parameter) {
    var boundScope = scope(parameter.getGenericElement());
    for (var bound : parameter.getBounds()) {
      if (bound.getKind() == TypeKind.DECLARED) {
        var result = resolve(bound, null, boundScope, false);
        if (result.value() == Nullness.NON_NULL) {
          var reason = "the non-null bound of " + parameter.getSimpleName();
          return new Result(
              Nullness.NON_NULL,
              result.source() == null ? reason : reason + " (" + result.source() + ")");
        }
      }
    }
    return UNKNOWN;
  }

  static String scope(Element element) {
    for (var e = element; e != null; e = e.getEnclosingElement()) {
      if (!(e.getKind().isClass()
          || e.getKind().isInterface()
          || e.getKind() == ElementKind.PACKAGE
          || e.getKind() == ElementKind.MODULE
          || e.getKind() == ElementKind.METHOD
          || e.getKind() == ElementKind.CONSTRUCTOR)) {
        continue;
      }
      boolean marked = annotated(e, MARKED);
      boolean unmarked = e.getKind() != ElementKind.MODULE && annotated(e, UNMARKED);
      if (marked && !unmarked) {
        return switch (e.getKind()) {
          case MODULE -> "@NullMarked on module " + e;
          case PACKAGE -> "@NullMarked on package " + e;
          case METHOD, CONSTRUCTOR -> "@NullMarked on " + e.getEnclosingElement() + "." + e;
          default -> "@NullMarked on " + e;
        };
      }
      if ((unmarked && !marked)
          || (e instanceof TypeElement type
              && type.getNestingKind() == NestingKind.TOP_LEVEL
              && annotated(e, "kotlin.Metadata"))) {
        return null;
      }
    }
    return null;
  }

  private static boolean annotated(Element element, String name) {
    return element.getAnnotationMirrors().stream()
        .anyMatch(a -> AnnotationPolicy.name(a).equals(name));
  }
}
