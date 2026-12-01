package org.bahmni.module.bahmnicore.service;

public interface ObsFormToServiceTypeMappingService {

    String getServiceTypeUuid(String ObsFormUuid);

    String getServiceTypeUuidByFormName(String obsFormName);

}
