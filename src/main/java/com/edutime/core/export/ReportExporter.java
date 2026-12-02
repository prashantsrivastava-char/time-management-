package com.edutime.core.export;

import java.util.List;

/**
 * Polymorphic report exporter contract supporting multiple output representations.
 */
public interface ReportExporter<T> {
    String getFormatKey();
    String getContentType();
    String getFileExtension();
    String export(List<? extends T> rows);
}
