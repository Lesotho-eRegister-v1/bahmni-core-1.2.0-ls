package org.bahmni.module.bahmnicore.dao;

public interface ObsFormToServiceTypeMappingDao {

    String getAppointmentServiceTypeFromObsFormUuid(String serviceTypeUuid);

    String getAppointmentServiceTypeByObsFormName(String obsFormName);
}
