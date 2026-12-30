package com.nowone.cm.restclient;

import com.nowone.cm.persistence.CmRepository;

public abstract class AbstractRestRepository<D, I, ID> extends AbstractCmRestClient<D, I, ID>
        implements CmRepository<D, ID> {}
