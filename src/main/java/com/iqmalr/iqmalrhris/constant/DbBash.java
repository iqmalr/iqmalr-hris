package com.iqmalr.iqmalrhris.constant;

public class DbBash {
    public static final String TENANT="m_tenant";
    public static final String USER_ACCOUNT="m_user_account";
    public static final String EMPLOYEE="m_employee";
    public static final String TEAM="m_team";
    public static final String LOCATION="m_location";
    public static final String ATTENDANCE="t_attendance";
    public static final String VISIT="t_visit";
    public static final String TRACK_POINT="t_track_point";
    public static final String ANOMALY="t_anomaly";
    public static final String TARGET="t_target";
    public static final String LEAVE_TYPE="m_leave_type";
    public static final String LEAVE_REQUEST="t_leave_request";
    public static final String SOFT_DELETE_FILTER="deleted_at IS NULL";
    public static final String SOFT_DELETE_SQL=" SET deleted_at = now() WHERE id = ?";
}
