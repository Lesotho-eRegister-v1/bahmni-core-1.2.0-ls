package org.bahmni.module.bahmnicore.dao.impl;

import org.bahmni.module.bahmnicore.dao.ObsFormToServiceTypeMappingDao;
import org.hibernate.SQLQuery;
import org.openmrs.api.db.hibernate.DbSession;
import org.openmrs.api.db.hibernate.DbSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ObsFormToServiceTypeMappingDaoImpl implements ObsFormToServiceTypeMappingDao {

    @Autowired
    private DbSessionFactory sessionFactory;

    public DbSession getSession(){
        return sessionFactory.getCurrentSession();
    }

    @Override
    public String getAppointmentServiceTypeFromObsFormUuid(String obsFormConceptUuid) {

        SQLQuery sqlQuery;
        sqlQuery = getSession().createSQLQuery("SELECT appointment_service_type_uuid "
                + " FROM obs_form_service_type_mapping where obs_form_concept_uuid=:obsFormUuid");
        sqlQuery.setString("obsFormUuid",obsFormConceptUuid);

        String serviceTypeUuid;
        serviceTypeUuid = (String) sqlQuery.uniqueResult();


        return serviceTypeUuid;
    }

    @Override
    public String getAppointmentServiceTypeByObsFormName(String obsFormName) {
        SQLQuery sqlQuery = getSession().createSQLQuery("SELECT appointment_service_type_uuid "
                + " FROM obs_form_service_type_mapping where obs_form_name=:obsFormName");
        sqlQuery.setString("obsFormName",obsFormName);

        @SuppressWarnings("unchecked")
        List<String> serviceTypeUuidList= sqlQuery.list();

        if (serviceTypeUuidList == null || serviceTypeUuidList.isEmpty()) {
            return null;
        }
        return serviceTypeUuidList.get(0);
    }

}
