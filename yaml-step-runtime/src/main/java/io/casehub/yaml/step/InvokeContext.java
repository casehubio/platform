package io.casehub.yaml.step;

import io.casehub.yaml.core.step.Declaration;
import io.casehub.yaml.core.step.InvokeBinding;

public record InvokeContext(Declaration declaration, InvokeBinding binding) {}
