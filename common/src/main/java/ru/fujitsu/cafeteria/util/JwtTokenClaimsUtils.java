package ru.fujitsu.cafeteria.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class JwtTokenClaimsUtils {

    public static final String USERNAME_CLAIM_NAME = "preferred_username";
    public static final String FIRSTNAME_CLAIM_NAME = "given_name";
    public static final String LASTNAME_CLAIM_NAME = "family_name";
    public static final String EMAIL_CLAIM_NAME = "family_name";
    public static final String ROLE_CLAIM_NAME = "role";
    public static final String CAFETERIA_ID_CLAIM_NAME = "cafeteria_id";

}
