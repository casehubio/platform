package io.casehub.yaml.step;

import io.casehub.platform.api.handler.Handler;
import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.core.step.InvokeBinding;
import io.casehub.yaml.plugin.api.Action;

public interface InvokeHandler extends Handler<InvokeContext, Action> {

    boolean supports(InvokeBinding binding);

    Action create(Declaration declaration, InvokeBinding binding);

    @Override
    default Action handle(InvokeContext context) {
        return create(context.declaration(), context.binding());
    }
}
