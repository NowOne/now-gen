;(function(window, $){
    "use strict";
// start ================================================================    
let innerJS = window.nowJS;
if(!innerJS) {
    innerJS = {};
    window.nowJS = innerJS;
}

if(!innerJS.utils) {
    innerJS.utils = {};
}


class CmSubject{
    
    constructor(target) {
        this._target = target || {};
        this._defaultName = '_default_';
        this._observers = {};
        
        this._isInit = false;
    }
    
    get isInit() {
        return this._isInit;
    }
   
    setValue(name, value) {
        if(this._target[name] === value) {
            return ;
        }
        
        const oldValue = this._target[name];
        this._target[name] = value;

        this.notify({name: name, value: value, oldValud: oldValue});
    }
    
    getValue(name) {
        return this._target[name];
    }
    
    removeValue(name) {
        
        const oldValue = this._target[name];
        
        if(!oldValue) {
            return;
        }
        
        delete this._target[name];
        
        this.notify({name: name, value: null, oldValue: oldValue});
    }
    
    init() {
        if( this.isInit) {
           return;
        }
        
        this._isInit = true;
    }
    
    /**
     * 구독한다. 
     * params: {name:name, observer: function(params)}
     */
    subscribe(params) { 
        
        if(!params) {
            return;
        }
        
        const name = params.name || this._defaultName;
        
        const observer = params.observer;
        if(!observer) {
            return;
        }
        
        if(!this._observers[name]) {
            this._observers[name] = [];
        }
        
        this._observers[name].push(observer);
    }
    
    /**
     * 구독을 해제한다.
     * params: {name:name, observer: function(params)}
     */
    unsubscribe(params) {
        
        if(!params) {
            return;
        }
        
        const name = params.name || this._defaultName;
    
        const observer = params.observer;
        if(!observer) {
            return;
        }
        
        if(!this._observers[name]) {
            return;
        }
        
        const observers = this._observers[name];
        
        const idx = observers.indexOf(observer);
        if (idx !== -1) {
            observers.splice(idx, 1); 
        }
        
    }
    
    /**
     * 구독자에게 알린다.
     * params: {name: name, value: null, oldValue: oldValue}
     */
    notify(params) {
        
        if(!params) {
            return;
        }
        
        const name = params.name || this._defaultName;
        
        if(!this._observers[name]) {
            return;
        }
        
        this._observers[name].forEach((observer) => observer(params));
    }
    
    /**
     * 자원 해제
     */
    destroy() {
        
        if(this._observers) {
            for (let key in this._observers) {
              delete this._observers[key];
            }
            
            this._observers = null;
        }
    }
    
}

innerJS.utils.CmSubject = CmSubject;

class CmProxySubject extends CmSubject {
    
    constructor(target) {
        super(target);
        
        this._targetProxy = null;
        this._revokeProxy = null;
    }
    
    init() {
        if( this.isInit) {
           return;
        }
        
        super.init();
        
        this._initProxy();
    }
    
    get proxy() {
        return this._targetProxy;
    }
    
    _initProxy() {
        const self = this;
        const {proxy, revoke} = Proxy.revocable(this._target, {
            set(target, name, value) {
                
                self.setValue(name, value);
                
                return true;
            }
            
        });
        
        this._targetProxy =proxy
        this._revokeProxy = revoke;
    }
    
    
    /**
     * 자원 해제
     */
    destroy() {
        
        super.destroy();
        
        if(this._revokeProxy) {
            this._revokeProxy();
            
            this._revokeProxy = null;
        }
        
        this._targetProxy = null;
        
    }
}

innerJS.utils.CmProxySubject = CmProxySubject;

// end ==================================================================
})(window, jQuery);