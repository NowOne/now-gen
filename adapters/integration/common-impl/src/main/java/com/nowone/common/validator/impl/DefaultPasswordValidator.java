package com.nowone.common.validator.impl;

import com.nowone.cm.validate.Validator;
import com.nowone.cm.validate.abst.AbstractValidator;
import com.nowone.cm.validate.dto.ValidParam;
import com.nowone.cm.validate.impl.LowerCaseCountValidator;
import com.nowone.cm.validate.impl.MaxLengthValidator;
import com.nowone.cm.validate.impl.MinLengthValidator;
import com.nowone.cm.validate.impl.NumberCountValidator;
import com.nowone.cm.validate.impl.RepeatCountValidator;
import com.nowone.cm.validate.impl.SpecialCharCountValidator;
import com.nowone.cm.validate.impl.UpperCaseCountValidator;
import com.nowone.common.inter.ConfigInterService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 비밀번호 변경시 비밀번호의 유효성의 검증한다.
 * @author nowone
 *
 */
@Service("defaultPasswordValidator")
public class DefaultPasswordValidator extends AbstractValidator {

    // 플랫폼 기본 로그인 설정의 하한. 회사 설정이 없는 경우에도 적용한다.
    private static final String PLATFORM_SPECIAL_CHARS = "`~!@#$%^&*()-_=+[]{};:'\"\\|,.<>/?";

    private static final Map<String, String> PLATFORM_POLICY = Map.of(
            "MAX_LENGTH", "30",
            "LOWER_CASE_COUNT", "1",
            "NUMBER_COUNT", "1",
            "REPEAT_COUNT", "3",
            "SPECIAL_CHAR_COUNT", "1",
            "SPECIAL_CHAR", PLATFORM_SPECIAL_CHARS);

    protected ConfigInterService configInterService;

    protected Map<String, Validator> validatorMap;

    public DefaultPasswordValidator(ConfigInterService configInterService) {

        super("password");

        this.configInterService = configInterService;

        initValidator(this.getNameMsgId());
    }

    protected void initValidator(String nameMsgId) {
        // validator 추가
        put(new MinLengthValidator(nameMsgId));
        put(new MaxLengthValidator(nameMsgId));
        put(new LowerCaseCountValidator(nameMsgId));
        put(new UpperCaseCountValidator(nameMsgId));
        put(new NumberCountValidator(nameMsgId));
        put(new RepeatCountValidator(nameMsgId));
        put(new SpecialCharCountValidator(nameMsgId));
    }

    @Override
    public String getName() {
        return "DEFAULT_PASSWORD";
    }

    protected void put(Validator validator) {
        if (validatorMap == null) {
            validatorMap = new HashMap<String, Validator>();
        }

        validatorMap.put(validator.getName(), validator);
    }

    protected void remove(String name) {
        if (validatorMap == null) {
            return;
        }

        validatorMap.remove(name);
    }

    /**
     * cache에 저장되어 있는 비밀번호 설정 정보를 가져온다.
     * @return
     */
    private Map<String, String> getConfigMap(String suffix) {

        Map<String, String> passConfigMap = new LinkedHashMap<>();

        int minLength = configInterService.getInt("password.min.length" + suffix, 0);
        if (minLength > 0) {
            passConfigMap.put("MIN_LENGTH", Integer.toString(minLength));
        }

        int maxLength = configInterService.getInt("password.max.length" + suffix, 0);
        if (maxLength > 0) {
            passConfigMap.put("MAX_LENGTH", Integer.toString(maxLength));
        }

        int upperCaseCount = configInterService.getInt("password.upper.case.count" + suffix, 0);
        if (upperCaseCount > 0) {
            passConfigMap.put("UPPER_CASE_COUNT", Integer.toString(upperCaseCount));
        }

        int lowerCaseCount = configInterService.getInt("password.lower.case.count" + suffix, 0);
        if (lowerCaseCount > 0) {
            passConfigMap.put("LOWER_CASE_COUNT", Integer.toString(lowerCaseCount));
        }

        int numberCount = configInterService.getInt("password.number.count" + suffix, 0);
        if (numberCount > 0) {
            passConfigMap.put("NUMBER_COUNT", Integer.toString(numberCount));
        }

        int repeatCount = configInterService.getInt("password.non.repeatable.count" + suffix, 1);
        if (repeatCount > 1) {
            passConfigMap.put("REPEAT_COUNT", Integer.toString(repeatCount));
        }

        int specialCharCount = configInterService.getInt("password.special.characters.count" + suffix, 0);
        String specialChars = configInterService.get("password.inputable.special.characters" + suffix);
        if (specialCharCount > 0) {
            if (specialChars == null && !suffix.isEmpty()) {
                specialChars = configInterService.get("password.inputable.special.characters");
            }
            passConfigMap.put("SPECIAL_CHAR", specialChars == null ? PLATFORM_SPECIAL_CHARS : specialChars);
            passConfigMap.put("SPECIAL_CHAR_COUNT", Integer.toString(specialCharCount));
        }

        return passConfigMap;
    }

    @Override
    public boolean check(ValidParam validParam) {

        char[] value = validParam.getValue();
        // 각 정책을 모두 만족해야 하므로 하위 정책의 완화가 상위 제약을 제거할 수 없다.
        for (Map<String, String> policy : getPolicies(validParam.getArg0())) {
            if (!checkPolicy(value, policy)) {
                return false;
            }
        }

        Map<String, String> additionalPolicy = validParam.getParamMap();
        return additionalPolicy == null || checkPolicy(value, additionalPolicy);
    }

    private List<Map<String, String>> getPolicies(String accountType) {
        List<Map<String, String>> policies = new ArrayList<>();
        policies.add(Map.of("MIN_LENGTH", "10"));
        policies.add(PLATFORM_POLICY);
        policies.add(getConfigMap(""));
        if (accountType != null) {
            policies.add(getConfigMap("." + accountType));
        }
        return policies;
    }

    private boolean checkPolicy(char[] value, Map<String, String> configMap) {
        // configMap : key:validator 이름 , value:valdator arg 값
        for (Map.Entry<String, String> entry : configMap.entrySet()) {

            if (!validatorMap.containsKey(entry.getKey()) || "SPECIAL_CHAR".equals(entry.getKey())) {
                continue;
            }

            Validator validator = validatorMap.get(entry.getKey());

            String arg = entry.getValue();

            boolean isValid = false;
            if ("SPECIAL_CHAR_COUNT".equals(validator.getName())) {
                // 특수 문자 개수 검사
                String specialChars = configMap.get("SPECIAL_CHAR");

                ValidParam vParam = ValidParam.builder()
                        .value(value)
                        .arg0(arg)
                        .arg1(specialChars)
                        .build();

                isValid = validator.check(vParam);
            } else {
                ValidParam vParam = ValidParam.builder().value(value).arg0(arg).build();

                isValid = validator.check(vParam);
            }

            if (!isValid) {
                return false;
            }
        }

        return true;
    }
}
