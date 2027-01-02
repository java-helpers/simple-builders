/*
 * MIT License
 *
 * Copyright (c) 2025-2026 Andreas Igel
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package org.javahelpers.simple.builders.core.util;

import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Custom ToStringStyle for builders that automatically handles TrackedValue fields. This style only
 * includes fields that have been set (TrackedValue.isSet() returns true) and unwraps their values
 * automatically.
 *
 * <p>This is the documented base class for custom builder styles configured via {@code
 * toStringStyle}: it keeps the {@link TrackedValue} unwrapping, and the {@link
 * #appendUnsetTrackedValue(StringBuffer, String, TrackedValue, Boolean)} hook lets subclasses
 * decide how unset fields render with a small override.
 */
public class BuilderToStringStyle extends ToStringStyle {

  private static final long serialVersionUID = 1L;

  public static final BuilderToStringStyle INSTANCE = new BuilderToStringStyle();

  public BuilderToStringStyle() {
    super();
    this.setUseClassName(true);
    this.setUseIdentityHashCode(false);
  }

  @Override
  public void append(StringBuffer buffer, String fieldName, Object value, Boolean fullDetail) {
    if (value instanceof TrackedValue<?> trackedValue) {
      if (trackedValue.isSet()) {
        super.append(buffer, fieldName, trackedValue.value(), fullDetail);
      } else {
        appendUnsetTrackedValue(buffer, fieldName, trackedValue, fullDetail);
      }
    } else {
      super.append(buffer, fieldName, value, fullDetail);
    }
  }

  /**
   * Hook deciding how a {@link TrackedValue} field that has not been set is rendered. The default
   * skips the field entirely; subclasses may override to render a placeholder instead, e.g.
   *
   * <pre>{@code
   * @Override
   * protected void appendUnsetTrackedValue(
   *     StringBuffer buffer, String fieldName, TrackedValue<?> value, Boolean fullDetail) {
   *   super.append(buffer, fieldName, "<unset>", fullDetail);
   * }
   * }</pre>
   *
   * to list unset fields with a {@code <unset>} marker.
   *
   * @param buffer the buffer to append to
   * @param fieldName the field name
   * @param value the unset tracked value
   * @param fullDetail whether full detail is requested
   */
  protected void appendUnsetTrackedValue(
      StringBuffer buffer, String fieldName, TrackedValue<?> value, Boolean fullDetail) {
    // default: unset fields are hidden
  }
}
