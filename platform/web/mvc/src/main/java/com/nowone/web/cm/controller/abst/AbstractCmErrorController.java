package com.nowone.web.cm.controller.abst;

import com.nowone.web.mvc.cm.http.service.ErrorHttpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

public class AbstractCmErrorController {

    protected final ErrorHttpService errorHttpService;

    public AbstractCmErrorController(ErrorHttpService errorHttpService) {
        this.errorHttpService = errorHttpService;
    }

    @RequestMapping(
            value = "${url.error.redirect:/error/state}",
            method = {RequestMethod.POST, RequestMethod.GET})
    public String errorRedriect(Model model, HttpServletRequest request, HttpServletResponse response) {
        return errorHttpService.errorRedirect(model, request, response);
    }

    /**
     * error code를 보여주지 않고 redirect 시킬 경우 처리
     * @param request
     * @param model
     * @return
     */
    @RequestMapping(
            value = "${url.error.user.lock:/error/userlock}",
            method = {RequestMethod.POST, RequestMethod.GET})
    public String userLock(Model model, HttpServletRequest request, HttpServletResponse response) {
        return errorHttpService.userLock(model, request, response);
    }

    @RequestMapping(
            value = "${url.error:/error}",
            method = {RequestMethod.POST, RequestMethod.GET})
    public String handleError(Model model, HttpServletRequest request, HttpServletResponse response) throws Exception {
        return errorHttpService.handleError(model, request, response);
    }

    /**
     * 403 access denied 처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    @RequestMapping(
            value = "${url.error.access.denied:/error/denied}",
            method = {RequestMethod.POST, RequestMethod.GET})
    public String accessDenied(Model model, HttpServletRequest request, HttpServletResponse response) {
        return errorHttpService.accessDenied(model, request, response);
    }
}
