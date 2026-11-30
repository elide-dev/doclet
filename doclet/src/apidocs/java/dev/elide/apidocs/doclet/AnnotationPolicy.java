/*
 * Copyright (c) 2026 Elide Technologies, Inc.
 * SPDX-License-Identifier: Apache-2.0 OR MIT
 */

package dev.elide.apidocs.doclet;

import java.lang.annotation.Documented;
import java.util.HashMap;
import java.util.Map;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.TypeElement;

/** Declaration and type-use annotations that form part of the published API. */
final class AnnotationPolicy {
  private final Map<String, String> labels = new HashMap<>();
  private boolean showAll;

  AnnotationPolicy() {
    for (var pkg :
        new String[] {
          "net.jcip.annotations",
          "javax.annotation.concurrent",
          "jakarta.annotation.concurrent",
          "org.apache.http.annotation"
        }) {
      add(pkg, "ThreadSafe", "thread-safe");
      add(pkg, "NotThreadSafe", "not thread-safe");
      add(pkg, "Immutable", "immutable");
      add(pkg, "GuardedBy", "guarded by lock");
    }
    add("com.google.errorprone.annotations", "Immutable", "immutable");
    add("com.google.errorprone.annotations", "MustBeClosed", "must be closed");
    add("javax.annotation", "CheckReturnValue", "check return value");
    add("jakarta.annotation", "CheckReturnValue", "check return value");
    add("java.lang", "SafeVarargs", "safe varargs");
    add("jdk.internal.vm.annotation", "ForceInline", "force inline");
    add("jdk.internal.vm.annotation", "DontInline", "do not inline");
    add("jdk.internal.vm.annotation", "IntrinsicCandidate", "intrinsic candidate");
    add("jdk.internal.vm.annotation", "Contended", "contention padding");
    add("com.google.errorprone.annotations", "CheckReturnValue", "check return value");
    add("com.google.errorprone.annotations", "CanIgnoreReturnValue", "return value may be ignored");
    add("com.google.errorprone.annotations.concurrent", "GuardedBy", "guarded by lock");
    add("org.checkerframework.checker.lock.qual", "GuardedBy", "guarded by lock");
    for (var pkg : new String[] {"androidx.annotation", "android.annotation"}) {
      add(pkg, "UiThread", "UI thread");
      add(pkg, "MainThread", "main thread");
      add(pkg, "WorkerThread", "worker thread");
      add(pkg, "BinderThread", "binder thread");
      add(pkg, "AnyThread", "any thread");
    }
    add("org.jetbrains.annotations", "Blocking", "blocking");
    add("org.jetbrains.annotations", "NonBlocking", "non-blocking");
    add("io.smallrye.common.annotation", "Blocking", "blocking");
    add("io.smallrye.common.annotation", "NonBlocking", "non-blocking");
    add("io.smallrye.common.annotation", "RunOnVirtualThread", "virtual thread");
    add("org.jspecify.annotations", "NullMarked", "null-marked");
    add("org.jspecify.annotations", "NullUnmarked", "null-unmarked");
  }

  private void add(String pkg, String name, String label) {
    labels.put(pkg + "." + name, label);
  }

  void register(String entry) {
    int separator = entry.indexOf('=');
    if (separator < 1) {
      throw new IllegalArgumentException("Expected a fully qualified annotation name and label");
    }
    var name = entry.substring(0, separator).strip();
    var label = entry.substring(separator + 1).strip();
    if (!name.contains(".") || !SourceVersion.isName(name) || label.lines().count() != 1) {
      throw new IllegalArgumentException("Expected a fully qualified annotation name and label");
    }
    labels.put(name, label);
  }

  void showAll() {
    showAll = true;
  }

  String label(AnnotationMirror mirror) {
    return labels.get(name(mirror));
  }

  boolean visible(AnnotationMirror mirror) {
    return showAll
        || label(mirror) != null
        || NullnessRules.qualifier(mirror) != null
        || mirror.getAnnotationType().asElement().getAnnotation(Documented.class) != null;
  }

  static String name(AnnotationMirror mirror) {
    return ((TypeElement) mirror.getAnnotationType().asElement()).getQualifiedName().toString();
  }
}
