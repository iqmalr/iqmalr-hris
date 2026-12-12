package com.iqmalr.iqmalrhris.constant;

public class Constant {
    public static final String EMPLOYEE_DUPLICATE="Username or employee code already used";
    public static final String TEAM_DUPLICATE="Team name already used";
    public static final String EMPLOYEE_NOT_FOUND="Employee not found";
    public static final String LOCATION_NOT_FOUND="Location not found";
    public static final String OFFICE_ADMIN_ONLY="Only an admin can manage office locations";
    public static final int DEFAULT_RADIUS_METERS=100;
    public static final double MAX_ACCURACY_METERS=100;
    public static final int DEFAULT_LIST_DAYS=30;
    public static final String NO_PROFILE="Employee profile required";
    public static final String ACCURACY_TOO_LOW="GPS accuracy is too low, try again with a better fix";
    public static final String OUTSIDE_GEOFENCE="You are not within the radius of any office";
    public static final String ALREADY_CHECKED_IN="You are already checked in";
    public static final String NOT_CHECKED_IN="You are not checked in";
    public static final String TEAM_NOT_FOUND="Team not found";
    public static final String TEAM_ONLY_FOR_SALES="Only sales can belong to a team";
    public static final String NOT_A_MANAGER="Team manager must be an employee with the manager role";
    public static final String MANAGER_HAS_TEAM="Cannot deactivate a manager who still manages a team";
    public static final String TENANT_DUPLICATE="Tenant code or admin username already used";
    public static final String INVALID_CREDENTIAL="Invalid credentials";
    public static final String LOGOUT_SUCCESS_MESSAGE = "You have been logged out successfully";
    public static final String BEARER_PREFIX="Bearer ";
    public static final String ROLE_CLAIM="role";
    public static final String TOKEN_LOGGED_OUT="Token has been logged out";
    public static final String TOKEN_INVALID="Invalid or expired token";
    public static final String VALIDATION_FAILED="Validation failed";
    public static final String USER_NOT_FOUND="User Not Found";
    public static final String BLACKLISTED_VALUE="blacklisted";
    public static final String UNAUTHENTICATED="Authentication required";
    public static final String ACCESS_DENIED="Access denied";
    public static final String INTERNAL_ERROR="Internal server error";
    public static final String DATA_CONFLICT="Data conflicts with an existing record";
    public static final String MALFORMED_REQUEST="Malformed request body or parameter";
    public static final String TOO_MANY_LOGIN="Too many failed login attempts, try again later";
    public static final String SECRET_TOO_SHORT="iqmalrhris.secret-key (env JWT_SECRET) must be at least 32 characters";
    public static final String SUPER_ADMIN_MISSING="No user exists: set env SUPER_ADMIN_USERNAME and SUPER_ADMIN_PASSWORD to create the first super admin";
    public static final String ROLE_NOT_ALLOWED="Role cannot be assigned through the API";
    public static final String CANNOT_DEACTIVATE_SELF="Cannot deactivate yourself";
    public static final String CANNOT_DEACTIVATE_LAST_ADMIN="Cannot deactivate the last admin of the tenant";
    public static final String OLD_PASSWORD_WRONG="Old password is wrong";

    public static final String REFRESH_TOKEN_INVALID="Invalid or expired refresh token";
    public static final String TOKEN_ACCOUNT_DEACTIVATED="Account deactivated";
    public static final String REFRESH_KEY_PREFIX="refresh:";
    public static final String USER_REVOKED_KEY_PREFIX="user:revoked:";

    public static final String ZONE_ID="Asia/Jakarta";
    public static final String REQUEST_ID_HEADER="X-Request-Id";
    public static final String MDC_REQUEST_ID="requestId";
    public static final String MDC_USER="user";
    public static final String LOGIN_FAIL_KEY_PREFIX="login:fail:";
    public static final int LOGIN_MAX_FAILURES=5;
    public static final long LOGIN_WINDOW_SECONDS=60;
    public static final String CODE_REGEX="^[A-Z0-9]+(-[A-Z0-9]+)*$";
    public static final int MAX_PAGE_SIZE=100;
}
