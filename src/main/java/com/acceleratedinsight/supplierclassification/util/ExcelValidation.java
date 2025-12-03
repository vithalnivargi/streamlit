package com.acceleratedinsight.supplierclassification.util;

import org.springframework.web.multipart.MultipartFile;

public class ExcelValidation {

	public boolean isValidExcelFile(MultipartFile file) {
		String filename = file.getOriginalFilename();
		return filename != null && (filename.endsWith(".xlsx") || filename.endsWith(".xls"));
	}
}
