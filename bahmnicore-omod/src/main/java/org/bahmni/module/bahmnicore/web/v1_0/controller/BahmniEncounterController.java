package org.bahmni.module.bahmnicore.web.v1_0.controller;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;
import org.bahmni.module.bahmnicore.web.v1_0.VisitClosedException;
import org.joda.time.DateTime;
import org.openmrs.Encounter;
import org.openmrs.Location;
import org.openmrs.Visit;
import org.openmrs.api.EncounterService;
import org.openmrs.api.LocationService;
import org.openmrs.api.OrderEntryException;
import org.openmrs.api.PatientService;
import org.openmrs.api.ProviderService;
import org.openmrs.module.appointments.model.Appointment;
import org.openmrs.module.appointments.model.AppointmentKind;
import org.openmrs.module.appointments.model.AppointmentServiceDefinition;
import org.openmrs.module.appointments.model.AppointmentServiceType;
import org.openmrs.module.appointments.service.AppointmentServiceDefinitionService;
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
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.bahmni.module.bahmnicore.util.MiscUtils.getFollowUpDateObservation;
import static org.bahmni.module.bahmnicore.util.MiscUtils.setUuidsForObservations;

@Controller
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/bahmnicore/bahmniencounter")
public class BahmniEncounterController extends BaseRestController {
    private EncounterService encounterService;
    private EmrEncounterService emrEncounterService;
    private EncounterTransactionMapper encounterTransactionMapper;
    private BahmniEncounterTransactionService bahmniEncounterTransactionService;
    private BahmniEncounterTransactionMapper bahmniEncounterTransactionMapper;
    private static Logger logger = LogManager.getLogger(BahmniEncounterController.class);

    private static final String DATE_PATTERN = "yyyy-MM-dd";

    @Autowired(required = false)
    LocationService locationService;

    @Autowired(required = false)
    ProviderService providerService;

    @Autowired(required = false)
    PatientService patientService;

    // Optional so the controller still loads where the appointments module is absent (e.g. integration tests)
    @Autowired(required = false)
    AppointmentServiceDefinitionService appointmentServiceDefinitionService;

    @Autowired(required = false)
    AppointmentsService appointmentsService;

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

        BahmniObservation artFollowUpObservation = getFollowUpDateObservation(
                bahmniEncounterTransaction.getObservations());

        if (artFollowUpObservation != null && appointmentsService != null && appointmentServiceDefinitionService != null) {
            createAppointmentForARTPatient(artFollowUpObservation, bahmniEncounterTransaction);
        }
        return bahmniEncounterTransactionService.save(bahmniEncounterTransaction);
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

    private AppointmentServiceType getServiceTypeByUuid(Set<AppointmentServiceType> serviceTypes, String serviceTypeUuid) {
        return serviceTypes.stream()
                .filter(avb -> avb.getUuid().equals(serviceTypeUuid)).findAny().get();
    }

    private void createAppointmentForARTPatient(BahmniObservation bahmniObs, BahmniEncounterTransaction bahmniEncounterTransaction) {
        DateFormat dateFormat = new SimpleDateFormat(DATE_PATTERN);
        Date startDate;
        Date endDate;

        if (bahmniObs != null) {
            // The current encounter has a follow up date
            try {
                startDate = dateFormat.parse(bahmniObs.getValueAsString());
                endDate = dateFormat.parse(bahmniObs.getValueAsString());

                Appointment appointment = new Appointment();

                // Get the current location
                Location location = locationService.getLocationByUuid(bahmniEncounterTransaction.getLocationUuid());

                // For a particular patient
                appointment.setPatient(patientService.getPatientByUuid(bahmniEncounterTransaction.getPatientUuid()));

                AppointmentServiceDefinition appointmentService;

                AppointmentServiceType appointmentServiceType;

                if (location.getName().toUpperCase().contains("ART")) {
                    // ART Clinic
                    appointmentService = appointmentServiceDefinitionService
                            .getAppointmentServiceByUuid("0c8dfd62-776a-4ddd-bcee-f2570c0721fa");

                    appointmentServiceType = getServiceTypeByUuid(appointmentService.getServiceTypes(true)
                            , "257dcd02-e539-46fb-b61c-b23e413935c2");

                } else if (location.getName().toUpperCase().contains("MCH")) {
                    // MCH Clinic
                    appointmentService = appointmentServiceDefinitionService
                            .getAppointmentServiceByUuid("e3d08a87-3e42-42cd-bf71-5e685b34e4a4");

                    appointmentServiceType = getServiceTypeByUuid(appointmentService.getServiceTypes(true)
                            , "e142a2be-c4f3-4ac7-8a9a-2f49e139530c");

                } else if (location.getName().toUpperCase().contains("ADOLESCENT")) {
                    // ADOLESCENT Clinic
                    appointmentService = appointmentServiceDefinitionService
                            .getAppointmentServiceByUuid("0e971f65-1ad2-4a5f-aee0-9126b4342ee3");

                    appointmentServiceType = getServiceTypeByUuid(appointmentService.getServiceTypes(true)
                            , "3a92aaa1-5d62-412b-8787-5144ff414ba4");
                } else {
                    // ART Clinic
                    appointmentService = appointmentServiceDefinitionService
                            .getAppointmentServiceByUuid("0c8dfd62-776a-4ddd-bcee-f2570c0721fa");

                    appointmentServiceType = getServiceTypeByUuid(appointmentService.getServiceTypes(true)
                            , "257dcd02-e539-46fb-b61c-b23e413935c2");
                }

                // Set the appointment service type
                appointment.setServiceType(appointmentServiceType);

                // Set the appointment Location
                appointment.setLocation(location);

                if (bahmniEncounterTransaction.getEncounterUuid() == null) {
                    // New encounter, first time an HIV Intake or Follow up is saved
                    appointment.setService(appointmentService);

                    if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                        appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                .getProviders().iterator().next().getUuid()));
                    }

                    appointment.setStartDateTime(startDate);
                    appointment.setEndDateTime(endDate);
                    appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                    appointment.setComments("");

                    appointmentsService.validateAndSave(appointment);

                } else if (bahmniEncounterTransaction.getEncounterUuid() != null) {
                    if (new DateTime(bahmniEncounterTransaction.getEncounterDateTime()).toDateMidnight()
                            .equals(new DateTime(new Date()).toDateMidnight())) {

                        // Search for the appointment using the parameters, patient, service type and location
                        List<Appointment> foundAppointments = appointmentsService.search(appointment);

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
                                searchedAppointment.setStartDateTime(startDate);
                                searchedAppointment.setEndDateTime(endDate);
                                appointmentsService.validateAndSave(searchedAppointment);
                            } else {
                                // Create a new future appointment for patient, for service in location
                                appointment.setService(appointmentService);

                                if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                                    appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                            .getProviders().iterator().next().getUuid()));
                                }

                                appointment.setStartDateTime(startDate);
                                appointment.setEndDateTime(endDate);
                                appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                                appointment.setComments("");

                                appointmentsService.validateAndSave(appointment);
                            }
                        } else {
                            // New encounter, first time an HIV Intake or Follow up is saved
                            appointment.setService(appointmentService);

                            if (!bahmniEncounterTransaction.getProviders().isEmpty()) {
                                appointment.setProvider(providerService.getProviderByUuid(bahmniEncounterTransaction
                                        .getProviders().iterator().next().getUuid()));
                            }

                            appointment.setStartDateTime(startDate);
                            appointment.setEndDateTime(endDate);
                            appointment.setAppointmentKind(AppointmentKind.valueOf("Scheduled"));
                            appointment.setComments("");

                            appointmentsService.validateAndSave(appointment);
                        }
                    }
                } else if (new DateTime(bahmniEncounterTransaction.getEncounterDateTime()).toDateMidnight()
                        .isBefore(new DateTime(new Date()).toDateMidnight())) {
                    // Happened before today and has a follow up date, therefore an EDIT of a retrospective visit

                    // Get all appointments in the future compared to the retrospective encounter date
                    List<Appointment> foundAppointments = appointmentsService.getAllAppointmentsInDateRange(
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
                            appointmentsService.validateAndSave(searchedAppointment);
                        }
                    }
                }
            } catch (ParseException e) {
                logger.warn("Unable to parse follow up date for appointment creation: " + e.getMessage());
            }
        }
    }
}
