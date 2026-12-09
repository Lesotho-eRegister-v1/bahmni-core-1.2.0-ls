package org.bahmni.module.bahmnicore.web.v1_0.controller;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.bahmni.module.bahmnicore.service.ObsFormToServiceTypeMappingService;
import org.bahmni.module.bahmnicore.web.v1_0.VisitClosedException;
import org.joda.time.DateTime;
import org.openmrs.Encounter;
import org.openmrs.Location;
import org.openmrs.Patient;
import org.openmrs.Visit;
import org.openmrs.api.*;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointments.model.Appointment;
import org.openmrs.module.appointments.model.AppointmentKind;
import org.openmrs.module.appointments.model.AppointmentServiceDefinition;
import org.openmrs.module.appointments.model.AppointmentServiceType;
import org.openmrs.module.appointments.service.AppointmentServiceDefinitionService;
import org.openmrs.module.appointments.service.AppointmentStatusMarkerService;
import org.openmrs.module.appointments.service.AppointmentsService;
import org.openmrs.module.bahmniemrapi.encountertransaction.contract.BahmniEncounterSearchParameters;
import org.openmrs.module.bahmniemrapi.encountertransaction.contract.BahmniEncounterTransaction;
import org.openmrs.module.bahmniemrapi.encountertransaction.contract.BahmniObservation;
import org.openmrs.module.bahmniemrapi.encountertransaction.mapper.BahmniEncounterTransactionMapper;
import org.openmrs.module.bahmniemrapi.encountertransaction.service.BahmniEncounterTransactionService;
import org.openmrs.module.emrapi.encounter.EmrEncounterService;
import org.openmrs.module.emrapi.encounter.EncounterTransactionMapper;
import org.openmrs.module.emrapi.encounter.domain.EncounterTransaction;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.v1_0.controller.BaseRestController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import static org.bahmni.module.bahmnicore.util.MiscUtils.setUuidsForObservations;
import static org.bahmni.module.bahmnicore.util.eRegisterMiscUtils.getFollowUpDateObservation;

@Controller
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/bahmnicore/bahmniencounter")
public class BahmniEncounterController extends BaseRestController {
    private EncounterService encounterService;
    private EmrEncounterService emrEncounterService;
    private EncounterTransactionMapper encounterTransactionMapper;
    private BahmniEncounterTransactionService bahmniEncounterTransactionService;
    private BahmniEncounterTransactionMapper bahmniEncounterTransactionMapper;
    private static Logger logger = LogManager.getLogger(BahmniEncounterController.class);

    public BahmniEncounterController() {
    }

    @Autowired
    public BahmniEncounterController(EncounterService encounterService,
                                     EmrEncounterService emrEncounterService, EncounterTransactionMapper encounterTransactionMapper,
                                     BahmniEncounterTransactionService bahmniEncounterTransactionService,
                                     BahmniEncounterTransactionMapper bahmniEncounterTransactionMapper) {
        this.encounterService = encounterService;
        this.emrEncounterService = emrEncounterService;
        this.encounterTransactionMapper = encounterTransactionMapper;
        this.bahmniEncounterTransactionService = bahmniEncounterTransactionService;
        this.bahmniEncounterTransactionMapper = bahmniEncounterTransactionMapper;
    }

    /* ***** MOLETSANE Changes ******/
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm";

    private static final String TIME_PATTERN = "HH:mm";

    private static final String DATE_PATTERN = "yyyy-MM-dd";

    @Autowired
    ObsFormToServiceTypeMappingService obsFormToServiceTypeMappingService;

    @Autowired
    private LocationService locationService;

    @Autowired
    private ProviderService providerService;

    @Autowired
    private PatientService patientService;

    private AppointmentServiceDefinitionService getAppointmentServiceDefinitionService() {
        return Context.getService(AppointmentServiceDefinitionService.class);
    }

    private AppointmentsService getAppointmentsService() {
        return Context.getService(AppointmentsService.class);
    }

    private AppointmentStatusMarkerService getAppointmentStatusMarkerService() {
        return Context.getService(AppointmentStatusMarkerService.class);
    }

    /* ****** End ****** */

    @RequestMapping(method = RequestMethod.GET, value = "/{uuid}")
    @ResponseBody
    public BahmniEncounterTransaction get(@PathVariable("uuid") String uuid, @RequestParam(value = "includeAll", required = false) Boolean includeAll) {
        EncounterTransaction encounterTransaction = emrEncounterService.getEncounterTransaction(uuid, includeAll);
        return bahmniEncounterTransactionMapper.map(encounterTransaction, includeAll);
    }

    @RequestMapping(method = RequestMethod.POST, value = "/find")
    @ResponseBody
    public BahmniEncounterTransaction find(@RequestBody BahmniEncounterSearchParameters encounterSearchParameters) {
        EncounterTransaction encounterTransaction = bahmniEncounterTransactionService.find(encounterSearchParameters);

        if (encounterTransaction != null) {
            return bahmniEncounterTransactionMapper.map(encounterTransaction, encounterSearchParameters.getIncludeAll());
        } else {
            return bahmniEncounterTransactionMapper.map(new EncounterTransaction(), false);
        }
    }

    @RequestMapping(method = RequestMethod.DELETE, value = "/{uuid}")
    @ResponseBody
    public void delete(@PathVariable("uuid") String uuid, @RequestParam(value = "reason", defaultValue = "web service call") String reason){
        String errorMessage = "Visit for this patient is closed. You cannot do an 'Undo Discharge' for the patient.";
        Visit visit = encounterService.getEncounterByUuid(uuid).getVisit();
        Date stopDate = visit.getStopDatetime();
        if(stopDate != null && stopDate.before(new Date())){
            throw new VisitClosedException(errorMessage);
        }
        else{
            BahmniEncounterTransaction bahmniEncounterTransaction = get(uuid,false);
            bahmniEncounterTransaction.setReason(reason);
            bahmniEncounterTransactionService.delete(bahmniEncounterTransaction);
        }
    }

    @RequestMapping(method = RequestMethod.POST)
    @ResponseBody
    @Transactional
    public BahmniEncounterTransaction update(@RequestBody BahmniEncounterTransaction bahmniEncounterTransaction) {
        setUuidsForObservations(bahmniEncounterTransaction.getObservations());

        /* ******   MOLETSANE Changes ****** */
        bahmniEncounterTransaction.getObservations().forEach( observationForm -> {
            String obsFormUuid = observationForm.getConceptUuid();
            String serviceTypeUuid = obsFormToServiceTypeMappingService.getServiceTypeUuid(obsFormUuid);

            BahmniObservation artFollowUpObservation = getFollowUpDateObservation(new ArrayList<>(Collections.singletonList(observationForm)));

            if(artFollowUpObservation != null)
                createPatientAppointment(observationForm, artFollowUpObservation, bahmniEncounterTransaction, serviceTypeUuid);

        });
        /* ******   End of Changes ******* */

        return bahmniEncounterTransactionService.save(bahmniEncounterTransaction);
    }

    private void createPatientAppointment(BahmniObservation observationForm, BahmniObservation bahmniObs, BahmniEncounterTransaction bahmniEncounterTransaction, String appointmentServiceTypeUuid) {
        DateFormat dateFormat = new SimpleDateFormat(DATE_PATTERN);

        /*  If dealing with form 2.0  */
        if (appointmentServiceTypeUuid == null){

            String formName = observationForm.getFormFieldPath().split("\\.")[0];
            appointmentServiceTypeUuid = obsFormToServiceTypeMappingService.getServiceTypeUuidByFormName(formName);

        }

        // The current encounter has a follow up date
        if(bahmniObs != null){

            try {

                AppointmentServiceType appointmentServiceType = getAppointmentServiceDefinitionService().getAppointmentServiceTypeByUuid(appointmentServiceTypeUuid);


                logger.info("\n============AppointmentServiceType Determined :============= \n" + appointmentServiceType + " \n\n\n======================================================================================\n\n\n\n\n\n\n\n\n");

                if (appointmentServiceType != null) {



                    System.out.println("Now in the IFFFFFFFFF after AppointmentServiceType != NULL!!!! \n\n\n===============\n\n");
                    System.out.println("=============Bahmni OBS=================");
                    System.out.println(bahmniObs);
                    System.out.println("\n===========Start Date=================");

                    Date startDate = dateFormat.parse(bahmniObs.getValueAsString());
                    Date endDate = dateFormat.parse(bahmniObs.getValueAsString());

                    System.out.println(startDate);
                    System.out.println("========================================");

                    Location location = locationService.getLocationByUuid(bahmniEncounterTransaction.getLocationUuid());
                    Patient patient = patientService.getPatientByUuid(bahmniEncounterTransaction.getPatientUuid());
                    AppointmentServiceDefinition appointmentServiceDefinition = appointmentServiceType.getAppointmentServiceDefinition();

                    Appointment appointment = new Appointment();

                    // For a particular patient,service type,Location
                    appointment.setPatient(patient);
                    appointment.setServiceType(appointmentServiceType);
                    appointment.setLocation(location);

                    if (bahmniEncounterTransaction.getEncounterUuid() == null) {
                        // New encounter, first time an HIV Intake or Follow up is saved
                        appointment.setService(appointmentServiceDefinition);

                        System.out.println("New encounter, first time an HIV Intake or Follow up is saved\n");

                        if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                            appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                    .getProviders().iterator().next().getUuid()));
                        }

                        appointment.setStartDateTime(startDate);
                        appointment.setEndDateTime(endDate);
                        appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                        appointment.setComments("");

                        Appointment savedAppointment = getAppointmentsService().validateAndSave(appointment);

                    } else if (bahmniEncounterTransaction.getEncounterUuid() != null) { //not first time encounter/editing form
                        if (new DateTime(bahmniEncounterTransaction.getEncounterDateTime()).toDateMidnight()
                                .equals(new DateTime(new Date()).toDateMidnight())) {

                            System.out.println("Not first time encounter/editing form\n");

                            // Search for the appointment using the parameters, patient, service type and location
                            List<Appointment> foundAppointments = getAppointmentsService().search(appointment);
                            System.out.println();

                            if (foundAppointments.iterator().hasNext()) {
                                // Can only have one and only one future appointment for the patient
                                // Sort the list in descending order first
                                List<Appointment> sortedAppointments = foundAppointments.stream()
                                        .sorted(Comparator.comparing(Appointment::getStartDateTime).reversed())
                                        .collect(Collectors.toList());

                                Appointment searchedAppointment = sortedAppointments.iterator().next();

                                // Check to see if the Follow Up date is in the future compared to today's date, only update
                                // an appointment in the future
                                if (new DateTime(searchedAppointment.getEndDateTime()).toDateMidnight()
                                        .isAfter(new DateTime(new Date()).toDateMidnight())) {

                                    // Update/Edit appointment with the new Follow up date if set in the future for the patient
                                    // , in same location, for same service
                                    if (searchedAppointment.getService().getId().equals(appointmentServiceDefinition.getAppointmentServiceId())) {

                                        searchedAppointment.setStartDateTime(startDate);
                                        searchedAppointment.setEndDateTime(endDate);
                                        getAppointmentsService().validateAndSave(searchedAppointment);

                                    } else {

                                        // Create a new future appointment for patient, for service in location
                                        appointment.setService(appointmentServiceDefinition);

                                        if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                                            appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                                    .getProviders().iterator().next().getUuid()));
                                        }

                                        appointment.setStartDateTime(startDate);
                                        appointment.setEndDateTime(endDate);
                                        appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                                        appointment.setComments("");

                                        getAppointmentsService().validateAndSave(appointment);
                                    }

                                } else {
                                    // Create a new future appointment for patient, for service in location
                                    appointment.setService(appointmentServiceDefinition);

                                    if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                                        appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                                .getProviders().iterator().next().getUuid()));
                                    }

                                    appointment.setStartDateTime(startDate);
                                    appointment.setEndDateTime(endDate);
                                    appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                                    appointment.setComments("");

                                    getAppointmentsService().validateAndSave(appointment);
                                }
                            } else {
                                // New encounter, first time an HIV Intake or Follow up is saved
                                appointment.setService(appointmentServiceDefinition);

                                if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                                    appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                            .getProviders().iterator().next().getUuid()));
                                }

                                appointment.setStartDateTime(startDate);
                                appointment.setEndDateTime(endDate);
                                appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                                appointment.setComments("");

                                getAppointmentsService().validateAndSave(appointment);
                            }
                        }else if (new DateTime(bahmniEncounterTransaction.getEncounterDateTime()).toDateMidnight()
                                .isBefore(new DateTime(new Date()).toDateMidnight())) {
                            // Happened before today and has a follow up date, therefore an EDIT of a retrospective visit

                            // Do nothing, determine how to tie a retrospective encounter with a particular appointment date
                            // The first date in the future as compared to the retrospective visit date
                            // getAllAppointmentsInDateRange

                            // Get all appointments in the future compared to the retrospective encounter date
                            List<Appointment> foundAppointments = getAppointmentsService().getAllAppointmentsInDateRange(
                                    bahmniEncounterTransaction.getEncounterDateTime(), new Date());

                            if (foundAppointments.iterator().hasNext()) {
                                // Can only have one and only one future appointment for the patient
                                // Sort the list in ascending order, smallest date in future compared to retrospective
                                // encounter date first
                                List<Appointment> sortedAppointments = foundAppointments.stream()
                                        .sorted(Comparator.comparing(Appointment::getStartDateTime))
                                        .collect(Collectors.toList());

                                Appointment searchedAppointment = sortedAppointments.iterator().next();

                                // Check to see if the Follow Up date is in the future compared to the retrospective
                                // encounter date, only update the first appointment in the future relative to encounter date
                                if (new DateTime(searchedAppointment.getEndDateTime()).toDateMidnight()
                                        .isAfter(new DateTime(bahmniEncounterTransaction.getEncounterDateTime())
                                                .toDateMidnight().plusDays(10))) {
                                    // Update/Edit appointment with the new Follow up date if set in the future for the patient
                                    // , in same location, for same service
                                    searchedAppointment.setStartDateTime(startDate);
                                    searchedAppointment.setEndDateTime(endDate);
                                    getAppointmentsService().validateAndSave(searchedAppointment);
                                }
                            }
                        }
                    }

                    //  Mark Appointments
                    Date todayMorning = new DateTime(bahmniEncounterTransaction.getEncounterDateTime()).toDate();
                    getAppointmentStatusMarkerService().markPatientFutureAppointments(patient,
                            appointmentServiceDefinition, todayMorning, startDate);

                }

            } catch (ParseException e) {
                // Use the openmrs logger to log the exception
            }
        }

    }


    public BahmniEncounterTransaction get(String encounterUuid) {
        Encounter encounter = encounterService.getEncounterByUuid(encounterUuid);
        boolean includeAll = false;
        EncounterTransaction encounterTransaction = encounterTransactionMapper.map(encounter, includeAll);
        return bahmniEncounterTransactionMapper.map(encounterTransaction, includeAll);
    }
    @ExceptionHandler(OrderEntryException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleOrderEntryException(OrderEntryException ex) {
        Map<String, String> errorBody = new HashMap<>();
        errorBody.put("message", "[" + ex.getMessage() + "]");
        Map<String, Object> responseBody = new HashMap<>();
        responseBody.put("error", errorBody);
        logger.warn("OrderEntryException: " + ex.getMessage());
        return new ResponseEntity<Object>(responseBody, HttpStatus.BAD_REQUEST);
    }

}
