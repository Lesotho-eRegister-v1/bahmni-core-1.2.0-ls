package org.bahmni.module.bahmnicore.service;

import java.util.Date;
import java.util.List;

public interface BahmniXDSService {
	public List<Object> FindDocumentsQuery(String patientIdentifier, Date fromDate, Date toDate);
	public String RetrieveDocumentSet(String documentId);
}
