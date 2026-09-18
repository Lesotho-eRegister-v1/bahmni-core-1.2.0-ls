package org.bahmni.module.bahmnicore.service.impl;

import org.apache.commons.lang3.reflect.MethodUtils;
import org.bahmni.module.bahmnicore.service.BahmniXDSService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.lang.reflect.InvocationTargetException;
import java.util.Date;
import java.util.List;

@Service
public class BahmniXDSServiceImpl implements BahmniXDSService {

	private static final String ADHOC_QUERY_SERVICE_BEAN_ID = "xdssender.XdsAdhocQueryService";
	private static final String RETRIEVE_DOCUMENT_SET_SERVICE_BEAN_ID = "xdsSender.XdsRetrieveDocumentSetService";

	@Autowired
	private ApplicationContext applicationContext;

	// The xds-sender module is invoked reflectively so bahmni-core has no compile-time dependency on it
	// (or on its dcm4chee/everest dependencies). The module must be deployed for these calls to succeed.

	@Override
	@SuppressWarnings("unchecked")
	public List<Object> FindDocumentsQuery(String patientIdentifier, Date fromDate, Date toDate) {
		Object adhocQueryService = applicationContext.getBean(ADHOC_QUERY_SERVICE_BEAN_ID);
		try {
			return (List<Object>) MethodUtils.invokeMethod(adhocQueryService, "queryXdsRegistry", patientIdentifier, fromDate, toDate);
		} catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			throw new IllegalStateException("Unable to process the document search query on the Health Information Exchange. Please check you internet connection and try again.", e);
		}
	}

	@Override
	public String RetrieveDocumentSet(String documentId) {
		Object retrieveDocumentSetService = applicationContext.getBean(RETRIEVE_DOCUMENT_SET_SERVICE_BEAN_ID);
		try {
			return (String) MethodUtils.invokeMethod(retrieveDocumentSetService, "RetrieveDocument", documentId);
		} catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			throw new IllegalStateException("Unable to retrieve the document from the Health Information Exchange. Please check you internet connection and try again.", e);
		}
	}
}
