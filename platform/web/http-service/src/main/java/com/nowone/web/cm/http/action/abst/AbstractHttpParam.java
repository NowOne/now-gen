package com.nowone.web.cm.http.action.abst;

import com.nowone.cm.exception.CmException;
import com.nowone.web.cm.http.action.HttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.DataBinder;
import org.springframework.validation.Validator;

public abstract class AbstractHttpParam implements HttpParam {

    private static final Pattern SIMPLE_PROPERTY_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    protected final HttpServletRequest request;
    protected final HttpServletResponse response;
    protected final Model model;
    protected final Validator validator;

    private Map<String, String> paramMapCache;

    public AbstractHttpParam(HttpServletRequest request, HttpServletResponse response) {

        this(request, response, null);
    }

    public AbstractHttpParam(HttpServletRequest request, HttpServletResponse response, Model model) {

        this(request, response, model, null);
    }

    public AbstractHttpParam(
            HttpServletRequest request, HttpServletResponse response, Model model, Validator validator) {

        this.request = request;
        this.response = response;
        this.model = model;
        this.validator = validator;
    }

    @Override
    public HttpServletRequest getRequest() {
        return request;
    }

    @Override
    public HttpServletResponse getResponse() {
        return response;
    }

    @Override
    public String getMethod() {
        String method = request.getMethod();
        return (method != null) ? method.toUpperCase(Locale.ROOT) : null;
    }

    @Override
    public String getParam(String name) {
        return request.getParameter(name);
    }

    @Override
    public String[] getParams(String name) {
        return request.getParameterValues(name);
    }

    @Override
    public Map<String, String> getParamMap() {
        if (paramMapCache != null) {
            return paramMapCache;
        }

        Map<String, String[]> parameters = request.getParameterMap();

        if (parameters == null || parameters.isEmpty()) {
            return paramMapCache = Collections.emptyMap();
        }

        Map<String, String> result = new LinkedHashMap<>(parameters.size());

        parameters.forEach((key, values) -> result.put(key, values != null && values.length > 0 ? values[0] : null));

        return paramMapCache = Collections.unmodifiableMap(result);
    }

    @Override
    public Model getModel() {
        return model;
    }

    /**
     * 타입 캐스팅 공통 로직 (Null-safe 처리 강화)
     */
    protected <T> T cast(String name, Object value, Class<T> clazz) {
        if (value == null) {
            return null;
        }

        if (!clazz.isInstance(value)) {
            throw new IllegalArgumentException(String.format(
                    "Attribute type mismatch. name=%s, expected=%s, actual=%s",
                    name, clazz.getName(), value.getClass().getName()));
        }
        return clazz.cast(value);
    }

    @Override
    public <T> T getAttr(String name, Class<T> clazz) {

        Object value = request.getAttribute(name);
        return cast(name, value, clazz);
    }

    @Override
    public void setAttr(String name, Object value) {
        request.setAttribute(name, value);
    }

    @Override
    public void removeAttr(String name) {
        request.removeAttribute(name);
    }

    @Override
    public <T> T getSessionAttr(String name, Class<T> clazz) {
        return Optional.ofNullable(request.getSession(false))
                .map(session -> cast(name, session.getAttribute(name), clazz))
                .orElse(null);
    }

    @Override
    public void setSessionAttr(String name, Object value) {
        if (value == null) {
            removeSessionAttr(name);
            return;
        }

        request.getSession(true).setAttribute(name, value);
    }

    @Override
    public void removeSessionAttr(String name) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.removeAttribute(name);
        }
    }

    @Override
    public <T> T bind(Class<T> clazz, boolean isValidate) {
        return bindRequest(clazz, isValidate, null);
    }

    @Override
    public <T> T bindAllowed(Class<T> clazz, boolean isValidate, Set<String> allowedFields) {
        Objects.requireNonNull(clazz, "clazz must not be null");
        if (allowedFields == null || allowedFields.isEmpty()) {
            throw new IllegalArgumentException("allowedFields must not be null or empty");
        }

        Set<String> writableProperties = new HashSet<>();
        for (PropertyDescriptor property : BeanUtils.getPropertyDescriptors(clazz)) {
            if (property.getWriteMethod() != null) {
                writableProperties.add(property.getName());
            }
        }
        Set<String> checkedFields = new HashSet<>();
        for (String name : allowedFields) {
            if (name == null || !SIMPLE_PROPERTY_NAME.matcher(name).matches() || !writableProperties.contains(name)) {
                throw new IllegalArgumentException("Invalid allowed property: " + name);
            }
            checkedFields.add(name);
        }
        return bindRequest(clazz, isValidate, checkedFields);
    }

    private <T> T bindRequest(Class<T> clazz, boolean isValidate, Set<String> checkedFields) {
        Objects.requireNonNull(clazz, "clazz must not be null");

        T target;
        try {
            target = clazz.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException e) {
            throw new CmException(e);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new CmException(e);
        }

        DataBinder binder = new DataBinder(target);
        Map<String, String[]> parameters = request.getParameterMap();
        MutablePropertyValues values = new MutablePropertyValues();
        if (checkedFields == null) {
            values.addPropertyValues(parameters);
        } else {
            // DataBinder에 전달하기 전에 정확히 일치하는 이름만 선택한다.
            for (String name : checkedFields) {
                if (parameters.containsKey(name)) {
                    values.add(name, parameters.get(name));
                }
            }
        }
        binder.bind(values);
        throwOnBindingErrors(binder.getBindingResult());

        if (isValidate && validator != null) {
            binder.addValidators(validator);
            binder.validate();
            throwOnBindingErrors(binder.getBindingResult());
        }

        return target;
    }

    private static void throwOnBindingErrors(BindingResult result) {
        if (result.hasErrors()) {
            throw new CmException(new BindException(result));
        }
    }
}
