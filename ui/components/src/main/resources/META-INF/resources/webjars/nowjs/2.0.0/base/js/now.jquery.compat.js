// 관리자 레이아웃에서만 기존 pagejs와 사이트 확장을 연결한다.
(function (now, $) {
    'use strict';

    // 기존 화면의 호출 방식과 jQuery 체이닝을 유지한다.
    $.i18n ??= window.i18next;
    $.t ??= window.i18next.t.bind(window.i18next);
    $.fn.localize ??= function (options) {
        return this.each(function () {
            now.web.localize(this, options);
        });
    };

    // site.custom.js의 ready 콜백 뒤에 최초 화면을 실행한다.
    now.web.pageReady = (run) => $(run);

    document.addEventListener('nowjs:dispose', ({ detail: { root, scope } }) => {
        if (scope === 'root') {
            $(root).off();
            return;
        }
        const children = root.querySelectorAll('*');
        $.cleanData(scope === 'children' ? children : [root, ...children]);
    });

    // fetch와 기존 $.ajax의 전역 오류를 서로 한 번씩만 전달한다.
    document.addEventListener('nowjs:ajax-error', ({ detail }) => {
        if (detail.fromJQuery) return;
        const event = $.Event('ajaxError', { fromNowJS: true });
        $(document).trigger(event, [detail.xhr, detail.settings, detail.error]);
    });
    $(document).on('ajaxError.nowJS', (event, xhr, settings, error) => {
        if (event.fromNowJS) return;
        document.dispatchEvent(new CustomEvent('nowjs:ajax-error', {
            cancelable: true,
            detail: { xhr, settings, error, fromJQuery: true },
        }));
    });
})(window.nowJS, window.jQuery);
