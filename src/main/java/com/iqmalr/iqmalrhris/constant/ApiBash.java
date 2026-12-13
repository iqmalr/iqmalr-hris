package com.iqmalr.iqmalrhris.constant;

public class ApiBash {
    public static final String DEACTIVATE="/{id}/deactivate";
    public static final String PASSWORD="/{id}/password";
    public static final String SUCCESS_LOGIN="Login successful";
    public static final String SUCCESS_REFRESH="Token refreshed";
    public static final String SUCCESS_LOGOUT="Logout success";
    public static final String SUCCESS_CREATE="Created successfully";
    public static final String SUCCESS_GET="Success";
    public static final String SUCCESS_UPDATE="Updated successfully";
    public static final String SUCCESS_DELETE="Deleted successfully";
    public static final String SUCCESS_DEACTIVATE="User deactivated";
    public static final String SUCCESS_PASSWORD="Password changed";

    public static final String AUTH="/api/v1/auth";
    public static final String LOGIN="/login";
    public static final String LOGOUT="/logout";
    public static final String REFRESH="/refresh";
    public static final String AUTH_LOGIN=AUTH+LOGIN;
    public static final String AUTH_REFRESH=AUTH+REFRESH;

    public static final String USERS="/api/v1/users";
    public static final String TENANTS="/api/v1/tenants";
    public static final String EMPLOYEES="/api/v1/employees";
    public static final String TEAMS="/api/v1/teams";
    public static final String LOCATIONS="/api/v1/locations";
    public static final String ATTENDANCES="/api/v1/attendances";
    public static final String VISITS="/api/v1/visits";
    public static final String VISIT_CHECK_IN="/{id}/check-in";
    public static final String VISIT_COMPLETE="/{id}/complete";
    public static final String VISIT_CANCEL="/{id}/cancel";
    public static final String REPORTS="/api/v1/reports";
    public static final String REPORT_SUMMARY="/summary";
    public static final String TRACKING="/api/v1/tracking";
    public static final String TRACK_POINTS="/points";
    public static final String TRACK_LATEST="/latest";
    public static final String TRACK_ROUTE="/route";
    public static final String ANOMALIES="/api/v1/anomalies";
    public static final String TARGETS="/api/v1/targets";
    public static final String LEAVE_TYPES="/api/v1/leave-types";
    public static final String LEAVES="/api/v1/leaves";
    public static final String LEAVE_BALANCE="/balance";
    public static final String LEAVE_APPROVE="/{id}/approve";
    public static final String LEAVE_REJECT="/{id}/reject";
    public static final String LEAVE_CANCEL="/{id}/cancel";
    public static final String WORK_DAYS="/me/work-days";
    public static final String CHECK_IN="/check-in";
    public static final String CHECK_OUT="/check-out";
    public static final String ME="/me";
    public static final String BY_ID="/{id}";

    public static final String[] SWAGGER_PATHS={"/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**"};
    public static final String[] ACTUATOR_PUBLIC_PATHS={"/actuator/health", "/actuator/health/**", "/actuator/info"};
}
