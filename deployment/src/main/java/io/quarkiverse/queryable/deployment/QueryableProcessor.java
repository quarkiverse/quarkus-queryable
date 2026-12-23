package io.quarkiverse.queryable.deployment;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.AnnotationValue;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.FieldInfo;
import org.jboss.jandex.IndexView;
import org.jboss.jandex.MethodInfo;
import org.jboss.jandex.Type;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import io.quarkiverse.queryable.runtime.QueryableOperation;
import io.quarkiverse.queryable.runtime.QueryableTypes;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.arc.deployment.GeneratedBeanBuildItem;
import io.quarkus.arc.deployment.GeneratedBeanGizmoAdaptor;
import io.quarkus.deployment.Capabilities;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.CombinedIndexBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.GeneratedResourceBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourceBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ReflectiveClassBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ReflectiveMethodBuildItem;
import io.quarkus.gizmo.AnnotationCreator;
import io.quarkus.gizmo.ClassCreator;
import io.quarkus.gizmo.ClassOutput;
import io.quarkus.gizmo.MethodCreator;
import io.quarkus.gizmo.MethodDescriptor;
import io.quarkus.rest.data.panache.deployment.ResourceMetadata;
import io.quarkus.rest.data.panache.deployment.RestDataResourceBuildItem;
import io.quarkus.rest.data.panache.deployment.methods.AddMethodImplementor;
import io.quarkus.rest.data.panache.deployment.methods.DeleteMethodImplementor;
import io.quarkus.rest.data.panache.deployment.methods.GetMethodImplementor;
import io.quarkus.rest.data.panache.deployment.methods.UpdateMethodImplementor;
import io.quarkus.rest.data.panache.deployment.properties.MethodProperties;
import io.quarkus.rest.data.panache.deployment.properties.ResourceProperties;
import io.quarkus.rest.data.panache.deployment.properties.ResourcePropertiesBuildItem;
import io.quarkus.rest.data.panache.deployment.utils.EntityTypeUtils;
import io.quarkus.resteasy.reactive.spi.GeneratedJaxRsResourceBuildItem;
import io.quarkus.resteasy.reactive.spi.GeneratedJaxRsResourceGizmoAdaptor;

class QueryableProcessor {

    private static final String FEATURE = "queryable";
    private static final DotName QRS = DotName.createSimple("io.quarkiverse.queryable.runtime.QRs");
    private static final DotName QUERYABLE_RESOURCE = DotName.createSimple(
            "io.quarkiverse.queryable.runtime.QueryableResource");
    private static final DotName ENTITY = DotName.createSimple("jakarta.persistence.Entity");
    private static final DotName ID = DotName.createSimple("jakarta.persistence.Id");
    private static final DotName PATH = DotName.createSimple("jakarta.ws.rs.Path");
    private static final DotName OPENAPI_TAG = DotName.createSimple(
            "org.eclipse.microprofile.openapi.annotations.tags.Tag");
    private static final DotName Q = DotName.createSimple("io.quarkiverse.queryable.runtime.Q");
    private static final DotName Q_LIKE = DotName.createSimple("io.quarkiverse.queryable.runtime.QLike");
    private static final DotName Q_R_LIKE = DotName.createSimple("io.quarkiverse.queryable.runtime.QRLike");
    private static final DotName Q_L_LIKE = DotName.createSimple("io.quarkiverse.queryable.runtime.QLLike");
    private static final DotName Q_LIST = DotName.createSimple("io.quarkiverse.queryable.runtime.QList");
    private static final DotName Q_LIKE_LIST = DotName.createSimple("io.quarkiverse.queryable.runtime.QLikeList");
    private static final DotName Q_NIL = DotName.createSimple("io.quarkiverse.queryable.runtime.QNil");
    private static final DotName Q_NOT_NIL = DotName.createSimple("io.quarkiverse.queryable.runtime.QNotNil");
    private static final DotName Q_LOGICAL_DELETE = DotName.createSimple(
            "io.quarkiverse.queryable.runtime.QLogicalDelete");
    private static final DotName Q_FILTER = DotName.createSimple("io.quarkiverse.queryable.runtime.QFilter");
    private static final DotName Q_FILTERS = DotName.createSimple("io.quarkiverse.queryable.runtime.QFilter$List");
    private static final DotName ELEMENT_COLLECTION = DotName.createSimple("jakarta.persistence.ElementCollection");
    private static final DotName TRANSIENT = DotName.createSimple("jakarta.persistence.Transient");
    private static final List<String> COMPARISON_PREFIXES = List.of("from", "gt", "efrom", "gte",
            "to", "lt", "eto", "lte", "range", "erange");
    private static final List<DotName> CALLBACK_ANNOTATIONS = List.of(
            DotName.createSimple("io.quarkiverse.queryable.runtime.PreFetch"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PostFetch"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PreList"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PostList"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PrePersist"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PostPersist"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PreUpdate"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PostUpdate"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PreDelete"),
            DotName.createSimple("io.quarkiverse.queryable.runtime.PostDelete"));

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    @BuildStep
    AdditionalBeanBuildItem registerOpenApiFilter(Capabilities capabilities) {
        if (!capabilities.isPresent("io.quarkus.smallrye.openapi")) {
            return null;
        }
        return AdditionalBeanBuildItem.builder()
                .addBeanClass("io.quarkiverse.queryable.runtime.QueryableOpenApiFilter")
                .setUnremovable()
                .setDefaultScope(DotName.createSimple("jakarta.enterprise.context.Dependent"))
                .build();
    }

    @BuildStep
    AdditionalBeanBuildItem registerRuntime() {
        return AdditionalBeanBuildItem.unremovableOf(
                "io.quarkiverse.queryable.runtime.QueryableEngine");
    }

    @BuildStep
    ReflectiveClassBuildItem registerFilterAnnotations() {
        return ReflectiveClassBuildItem.builder(
                "io.quarkiverse.queryable.runtime.QFilter",
                "io.quarkiverse.queryable.runtime.QFilter$List",
                "org.hibernate.annotations.Filter",
                "org.hibernate.annotations.Filters")
                .methods().reason("Queryable Hibernate filter annotations").build();
    }

    @BuildStep
    NativeImageResourceBuildItem registerOpenApiRoutes() {
        return new NativeImageResourceBuildItem("META-INF/queryable/openapi-routes");
    }

    @BuildStep
    void registerCallbackMethods(CombinedIndexBuildItem combinedIndex,
            BuildProducer<ReflectiveMethodBuildItem> reflectiveMethods) {
        for (DotName annotation : CALLBACK_ANNOTATIONS) {
            for (AnnotationInstance callback : combinedIndex.getIndex().getAnnotations(annotation)) {
                if (callback.target().kind() == AnnotationTarget.Kind.METHOD) {
                    reflectiveMethods.produce(new ReflectiveMethodBuildItem(
                            "Queryable REST lifecycle callback", callback.target().asMethod()));
                }
            }
        }
    }

    @BuildStep
    void generateResources(CombinedIndexBuildItem combinedIndex,
            Capabilities capabilities,
            BuildProducer<GeneratedJaxRsResourceBuildItem> resourceProducer,
            BuildProducer<GeneratedBeanBuildItem> beanProducer,
            BuildProducer<AdditionalBeanBuildItem> additionalBeans,
            BuildProducer<GeneratedResourceBuildItem> generatedResources,
            BuildProducer<RestDataResourceBuildItem> restDataResources,
            BuildProducer<ResourcePropertiesBuildItem> resourceProperties) {
        ClassOutput jaxRsOutput = new GeneratedJaxRsResourceGizmoAdaptor(resourceProducer);
        ClassOutput beanOutput = new GeneratedBeanGizmoAdaptor(beanProducer);
        List<String> openApiRoutes = new ArrayList<>();
        Map<String, String> exposedEntities = new HashMap<>();
        Map<String, String> exposedPaths = new HashMap<>();
        for (AnnotationInstance annotation : combinedIndex.getIndex().getAnnotations(QRS)) {
            if (annotation.target().kind() != AnnotationTarget.Kind.CLASS) {
                continue;
            }
            IndexView index = combinedIndex.getIndex();
            ClassInfo annotatedClass = annotation.target().asClass();
            QueryableResourceTypes resourceTypes = queryableResourceTypes(annotatedClass, index);
            String entityName = resourceTypes == null ? annotatedClass.name().toString() : resourceTypes.entityName();
            String previous = exposedEntities.putIfAbsent(entityName, annotatedClass.name().toString());
            if (previous != null) {
                throw new IllegalStateException("Entity " + entityName + " is exposed by both " + previous
                        + " and " + annotatedClass.name());
            }
            String path = annotation.value().asString().replaceAll("^/+|/+$", "");
            previous = exposedPaths.putIfAbsent(path, annotatedClass.name().toString());
            if (previous != null) {
                throw new IllegalStateException("@QRs path " + annotation.value().asString()
                        + " is exposed by both " + previous + " and " + annotatedClass.name());
            }
            if (resourceTypes != null) {
                ClassInfo entity = index.getClassByName(DotName.createSimple(resourceTypes.entityName()));
                addOpenApiRoutes(openApiRoutes, annotation.value().asString(), tagName(annotatedClass, entity),
                        annotatedClass);
                generateQueryableResource(jaxRsOutput, beanOutput, annotatedClass, resourceTypes, annotation, index,
                        additionalBeans, restDataResources, resourceProperties, capabilities);
                continue;
            }
            ClassInfo entity = annotatedClass;
            if (!entity.hasAnnotation(ENTITY)) {
                throw new IllegalStateException("@QRs can only annotate a JPA @Entity or a class implementing "
                        + "QueryableResource<Entity, ID>: " + entity.name());
            }
            String resourceName = generatedResourceName(entityName);
            String tag = tagName(entity, entity);
            addOpenApiRoutes(openApiRoutes, annotation.value().asString(), tag, null);
            generateResource(jaxRsOutput, resourceName, entityName, annotation,
                    queryParameters(entity, index), tag);
            String adapterName = resourceName + "RestDataAdapter";
            generateRestDataAdapter(beanOutput, adapterName, entityName);

            restDataResources.produce(new RestDataResourceBuildItem(
                    new ResourceMetadata(adapterName, adapterName, null, entityName,
                            idType(index, entity),
                            EntityTypeUtils.getEntityFields(index, entityName))));

            MethodProperties listProperties = new MethodProperties(
                    false, "", new String[0], List.of());
            ResourceProperties properties = new ResourceProperties(
                    true, annotation.value().asString(), true, false, "",
                    new String[0], false, List.of(), Map.of("list", listProperties));
            resourceProperties.produce(new ResourcePropertiesBuildItem(adapterName, properties));
        }
        generatedResources.produce(new GeneratedResourceBuildItem("META-INF/queryable/openapi-routes",
                String.join("\n", openApiRoutes).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private void addOpenApiRoutes(List<String> routes, String path, String tag, ClassInfo resourceClass) {
        String base = "/" + path.replaceAll("^/+|/+$", "");
        addOpenApiRoute(routes, "GET", base, tag);
        addOpenApiRoute(routes, "POST", base, tag);
        addOpenApiRoute(routes, "GET", base + "/{id}", tag);
        addOpenApiRoute(routes, "PUT", base + "/{id}", tag);
        addOpenApiRoute(routes, "DELETE", base + "/{id}", tag);
        addOpenApiRoute(routes, "GET", base + "/count", tag);
        if (resourceClass == null) {
            return;
        }
        for (MethodInfo method : resourceClass.methods()) {
            for (String verb : List.of("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS")) {
                if (!method.hasAnnotation(DotName.createSimple("jakarta.ws.rs." + verb))) {
                    continue;
                }
                AnnotationInstance methodPath = method.declaredAnnotation(PATH);
                String suffix = methodPath == null ? "" : methodPath.value().asString().replaceAll("^/+|/+$", "");
                addOpenApiRoute(routes, verb, suffix.isEmpty() ? base : base + "/" + suffix, tag);
            }
        }
    }

    private void addOpenApiRoute(List<String> routes, String verb, String path, String tag) {
        var encoder = Base64.getUrlEncoder().withoutPadding();
        routes.add(verb + "\t" + encoder.encodeToString(path.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                + "\t" + encoder.encodeToString(tag.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private void generateQueryableResource(ClassOutput output, ClassOutput beanOutput, ClassInfo resourceClass,
            QueryableResourceTypes types, AnnotationInstance qrs, IndexView index,
            BuildProducer<AdditionalBeanBuildItem> additionalBeans,
            BuildProducer<RestDataResourceBuildItem> restDataResources,
            BuildProducer<ResourcePropertiesBuildItem> resourceProperties, Capabilities capabilities) {
        ClassInfo entity = index.getClassByName(DotName.createSimple(types.entityName()));
        String resourceName = resourceClass.name() + "QueryableRoutes";
        String tag = tagName(resourceClass, entity);
        AnnotationInstance path = resourceClass.declaredAnnotation(PATH);
        if (path != null && !path.value().asString().equals(qrs.value().asString())) {
            throw new IllegalStateException("@Path and @QRs must declare the same path on " + resourceClass.name());
        }
        additionalBeans.produce(AdditionalBeanBuildItem.builder()
                .addBeanClass(resourceClass.name().toString())
                .setDefaultScope(DotName.createSimple("jakarta.enterprise.context.Dependent"))
                .setUnremovable().build());
        Set<String> customRoutes = customRoutes(resourceClass);
        Set<String> overrides = interfaceOverrides(resourceClass);
        String adapterName = resourceName + "RestDataAdapter";
        String defaultsName = resourceName + "DefaultOperations";
        generateRestDataAdapter(beanOutput, adapterName, types.entityName());
        generateDefaultOperations(beanOutput, defaultsName, adapterName, types, qrs, index, capabilities);
        generateResource(output, resourceName, types.entityName(), qrs,
                queryParameters(entity, index), tag, resourceClass.name().toString(), types.idName(),
                customRoutes, overrides, defaultsName, resourceClass, path == null);

        restDataResources.produce(new RestDataResourceBuildItem(
                new ResourceMetadata(adapterName, adapterName, null, types.entityName(), types.idName(),
                        EntityTypeUtils.getEntityFields(index, types.entityName()))));
        Map<String, MethodProperties> disabled = new HashMap<>();
        disabled.put("list", new MethodProperties(false, "", new String[0], List.of()));
        for (String operation : List.of("get", "add", "update", "delete")) {
            String override = operation.equals("add") ? "create" : operation;
            if (customRoutes.contains(override) || overrides.contains(override)) {
                disabled.put(operation, new MethodProperties(false, "", new String[0], List.of()));
            }
        }
        resourceProperties.produce(new ResourcePropertiesBuildItem(adapterName,
                new ResourceProperties(true, qrs.value().asString(), true, false, "",
                        new String[0], false, resourceAnnotations(resourceClass), disabled)));
    }

    private List<AnnotationInstance> resourceAnnotations(ClassInfo resourceClass) {
        List<AnnotationInstance> annotations = new ArrayList<>();
        for (AnnotationInstance annotation : resourceClass.declaredAnnotations()) {
            String name = annotation.name().toString();
            if (name.startsWith("jakarta.annotation.security.") || name.startsWith("io.quarkus.security.")) {
                annotations.add(annotation);
            }
        }
        return annotations;
    }

    private void generateDefaultOperations(ClassOutput beanOutput, String className, String adapterName,
            QueryableResourceTypes types, AnnotationInstance qrs, IndexView index, Capabilities capabilities) {
        ClassOutput stripped = (name, data) -> {
            ClassReader reader = new ClassReader(data);
            ClassWriter writer = new ClassWriter(0);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions) {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    return new MethodVisitor(Opcodes.ASM9, delegate) {
                        @Override
                        public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                            if (descriptor.startsWith("Ljakarta/ws/rs/")) {
                                return null;
                            }
                            return super.visitAnnotation(descriptor, visible);
                        }
                    };
                }
            }, 0);
            beanOutput.write(name, writer.toByteArray());
        };
        try (ClassCreator creator = ClassCreator.builder().classOutput(stripped).className(className)
                .interfaces("io.quarkiverse.queryable.runtime.QueryableDefaultOperations").build()) {
            creator.addAnnotation(jakarta.enterprise.context.ApplicationScoped.class);
            var adapter = creator.getFieldCreator("adapter", adapterName);
            adapter.setModifiers(Modifier.PUBLIC);
            adapter.addAnnotation(jakarta.inject.Inject.class);
            var metadata = new ResourceMetadata(adapterName, adapterName, null, types.entityName(), types.idName(),
                    EntityTypeUtils.getEntityFields(index, types.entityName()));
            var properties = new ResourceProperties(true, qrs.value().asString(), true, false, "",
                    new String[0], false, List.of(), Map.of());
            new AddMethodImplementor(capabilities).implement(creator, metadata, properties, adapter.getFieldDescriptor());
            new UpdateMethodImplementor(capabilities).implement(creator, metadata, properties, adapter.getFieldDescriptor());
            new DeleteMethodImplementor(capabilities).implement(creator, metadata, properties, adapter.getFieldDescriptor());
            new GetMethodImplementor(capabilities).implement(creator, metadata, properties, adapter.getFieldDescriptor());

            var create = creator.getMethodCreator("create", Response.class, Object.class, UriInfo.class);
            var created = create.invokeVirtualMethod(
                    MethodDescriptor.ofMethod(className, "add", "org.jboss.resteasy.reactive.RestResponse",
                            types.entityName(), UriInfo.class.getName()),
                    create.getThis(), create.checkCast(create.getMethodParam(0), types.entityName()),
                    create.getMethodParam(1));
            create.returnValue(create.invokeVirtualMethod(MethodDescriptor.ofMethod(
                    "org.jboss.resteasy.reactive.RestResponse", "toResponse", Response.class.getName()), created));

            var update = creator.getMethodCreator("update", Response.class, Object.class, Object.class, UriInfo.class);
            var updated = update.invokeVirtualMethod(
                    MethodDescriptor.ofMethod(className, "update", "org.jboss.resteasy.reactive.RestResponse",
                            types.idName(), types.entityName(), UriInfo.class.getName()),
                    update.getThis(), update.checkCast(update.getMethodParam(0), types.idName()),
                    update.checkCast(update.getMethodParam(1), types.entityName()), update.getMethodParam(2));
            update.returnValue(update.invokeVirtualMethod(MethodDescriptor.ofMethod(
                    "org.jboss.resteasy.reactive.RestResponse", "toResponse", Response.class.getName()), updated));

            for (String operation : List.of("delete", "get")) {
                var method = creator.getMethodCreator(operation, Response.class, Object.class);
                var result = method.invokeVirtualMethod(
                        MethodDescriptor.ofMethod(className, operation, "org.jboss.resteasy.reactive.RestResponse",
                                types.idName()),
                        method.getThis(), method.checkCast(method.getMethodParam(0), types.idName()));
                method.returnValue(method.invokeVirtualMethod(MethodDescriptor.ofMethod(
                        "org.jboss.resteasy.reactive.RestResponse", "toResponse", Response.class.getName()), result));
            }
        }
    }

    private Set<String> customRoutes(ClassInfo resourceClass) {
        Set<String> routes = new LinkedHashSet<>();
        for (MethodInfo method : resourceClass.methods()) {
            AnnotationInstance path = method.declaredAnnotation(PATH);
            String value = path == null ? "" : path.value().asString().replaceAll("^/+|/+$", "");
            boolean item = value.matches("\\{[^{}:]+\\}");
            String operation = null;
            if (method.hasAnnotation(DotName.createSimple("jakarta.ws.rs.GET"))) {
                operation = value.isEmpty() ? "list" : item ? "get" : null;
            } else if (method.hasAnnotation(DotName.createSimple("jakarta.ws.rs.POST")) && value.isEmpty()) {
                operation = "create";
            } else if (method.hasAnnotation(DotName.createSimple("jakarta.ws.rs.PUT")) && item) {
                operation = "update";
            } else if (method.hasAnnotation(DotName.createSimple("jakarta.ws.rs.DELETE")) && item) {
                operation = "delete";
            }
            if (operation != null && !routes.add(operation)) {
                throw new IllegalStateException("Multiple custom handlers for " + operation + " on " + resourceClass.name());
            }
        }
        return routes;
    }

    private Set<String> interfaceOverrides(ClassInfo resourceClass) {
        Set<String> overrides = new LinkedHashSet<>();
        for (MethodInfo method : resourceClass.methods()) {
            String name = method.name();
            int parameters = name.equals("list") ? 1 : name.equals("update") ? 3 : 2;
            if (List.of("list", "get", "create", "update", "delete").contains(name)
                    && method.parametersCount() == parameters
                    && method.parameterType(parameters - 1).name()
                            .equals(DotName.createSimple("io.quarkiverse.queryable.runtime.QueryableContext"))) {
                overrides.add(name);
            }
        }
        return overrides;
    }

    private QueryableResourceTypes queryableResourceTypes(ClassInfo resourceClass, IndexView index) {
        for (Type interfaceType : resourceClass.interfaceTypes()) {
            if (!interfaceType.name().equals(QUERYABLE_RESOURCE)) {
                continue;
            }
            if (interfaceType.kind() != Type.Kind.PARAMETERIZED_TYPE
                    || interfaceType.asParameterizedType().arguments().size() != 2) {
                throw new IllegalStateException("@QRs resource " + resourceClass.name()
                        + " must implement QueryableResource<Entity, ID> with concrete types");
            }
            Type entityArgument = interfaceType.asParameterizedType().arguments().get(0);
            Type idArgument = interfaceType.asParameterizedType().arguments().get(1);
            if (entityArgument.kind() != Type.Kind.CLASS || idArgument.kind() != Type.Kind.CLASS) {
                throw new IllegalStateException("@QRs resource " + resourceClass.name()
                        + " must declare concrete entity and ID types on QueryableResource");
            }
            ClassInfo entity = index.getClassByName(entityArgument.name());
            if (entity == null || !entity.hasAnnotation(ENTITY)) {
                throw new IllegalStateException("QueryableResource entity " + entityArgument.name()
                        + " must be indexed and annotated with @Entity");
            }
            String actualId = idType(index, entity);
            String declaredId = boxedType(idArgument.name().toString());
            if (!boxedType(actualId).equals(declaredId)) {
                throw new IllegalStateException("QueryableResource ID type " + idArgument.name()
                        + " does not match @Id type " + actualId + " on " + entity.name());
            }
            return new QueryableResourceTypes(entity.name().toString(), declaredId);
        }
        return null;
    }

    private String boxedType(String name) {
        return switch (name) {
            case "boolean" -> "java.lang.Boolean";
            case "byte" -> "java.lang.Byte";
            case "short" -> "java.lang.Short";
            case "int" -> "java.lang.Integer";
            case "long" -> "java.lang.Long";
            case "float" -> "java.lang.Float";
            case "double" -> "java.lang.Double";
            case "char" -> "java.lang.Character";
            default -> name;
        };
    }

    private String tagName(ClassInfo resourceClass, ClassInfo entityClass) {
        AnnotationInstance resourceTag = resourceClass == null ? null : resourceClass.declaredAnnotation(OPENAPI_TAG);
        if (resourceTag != null && resourceTag.value("name") != null && !resourceTag.value("name").asString().isBlank()) {
            return resourceTag.value("name").asString();
        }
        AnnotationInstance entityTag = entityClass == null ? null : entityClass.declaredAnnotation(OPENAPI_TAG);
        if (entityTag != null && entityTag.value("name") != null && !entityTag.value("name").asString().isBlank()) {
            return entityTag.value("name").asString();
        }
        String entityName = entityClass == null ? resourceClass.name().toString() : entityClass.name().toString();
        return entityName.substring(entityName.lastIndexOf('.') + 1);
    }

    private String generatedResourceName(String entityName) {
        String simpleName = entityName.substring(entityName.lastIndexOf('.') + 1);
        int modelSegment = entityName.indexOf(".model.");
        if (modelSegment >= 0) {
            return entityName.substring(0, modelSegment)
                    + ".service.rs."
                    + entityName.substring(modelSegment + ".model.".length(),
                            entityName.length() - simpleName.length())
                    + simpleName
                    + "QueryableResource";
        }
        int packageEnd = entityName.lastIndexOf('.');
        return entityName.substring(0, packageEnd) + ".service.rs."
                + simpleName + "QueryableResource";
    }

    private void generateResource(ClassOutput classOutput, String resourceName, String entityName,
            AnnotationInstance annotation, List<String> queryParameters, String tag) {
        generateResource(classOutput, resourceName, entityName, annotation, queryParameters, tag, null, null,
                Set.of(), Set.of(), null, null, false);
    }

    private void generateResource(ClassOutput classOutput, String resourceName, String entityName,
            AnnotationInstance annotation, List<String> queryParameters, String tag,
            String userResourceName, String idType, Set<String> customRoutes, Set<String> overrides,
            String defaultsName, ClassInfo customResourceClass, boolean forwardCustomMethods) {
        try (ClassCreator creator = ClassCreator.builder()
                .classOutput(classOutput)
                .className(resourceName)
                .superClass("io.quarkiverse.queryable.runtime.QueryableGeneratedResource")
                .build()) {
            creator.addAnnotation(Path.class).addValue("value", annotation.value().asString());
            creator.addAnnotation(OPENAPI_TAG.toString()).addValue("name", tag);
            if (userResourceName != null) {
                ClassInfo resourceClass = customResourceClass;
                if (resourceClass != null) {
                    for (AnnotationInstance classAnnotation : resourceClass.declaredAnnotations()) {
                        String name = classAnnotation.name().toString();
                        if (name.startsWith("jakarta.annotation.security.") || name.startsWith("io.quarkus.security.")
                                || name.equals(Consumes.class.getName()) || name.equals(Produces.class.getName())) {
                            creator.addAnnotation(classAnnotation);
                        }
                    }
                }
            }

            io.quarkus.gizmo.FieldDescriptor userResourceField = null;
            io.quarkus.gizmo.FieldDescriptor defaultsField = null;
            if (userResourceName != null) {
                var fieldCreator = creator.getFieldCreator("userResource", userResourceName);
                fieldCreator.setModifiers(Modifier.PUBLIC);
                fieldCreator.addAnnotation(jakarta.inject.Inject.class);
                userResourceField = fieldCreator.getFieldDescriptor();
                var defaults = creator.getFieldCreator("defaultOperations", defaultsName);
                defaults.setModifiers(Modifier.PUBLIC);
                defaults.addAnnotation(jakarta.inject.Inject.class);
                defaultsField = defaults.getFieldDescriptor();
            }

            MethodCreator constructor = creator.getMethodCreator("<init>", void.class);
            constructor.setParameterNames(new String[0]);
            constructor.invokeSpecialMethod(
                    MethodDescriptor.ofConstructor(
                            "io.quarkiverse.queryable.runtime.QueryableGeneratedResource", Class.class),
                    constructor.getThis(), constructor.loadClass(entityName));
            constructor.returnVoid();

            if (!customRoutes.contains("list")) {
                createListMethod(creator, queryParameters, overrides.contains("list") ? userResourceField : null,
                        defaultsField, overrides.contains("list") ? customResourceClass : null);
            }
            if (userResourceName != null) {
                generateQueryableMethods(creator, userResourceField, defaultsField, entityName, idType, customRoutes,
                        overrides, customResourceClass);
            }
            if (forwardCustomMethods) {
                generateCustomMethods(creator, userResourceField, customResourceClass);
            }
        }
    }

    private void generateCustomMethods(ClassCreator creator, io.quarkus.gizmo.FieldDescriptor userResourceField,
            ClassInfo resourceClass) {
        for (MethodInfo custom : resourceClass.methods()) {
            boolean endpoint = custom.hasAnnotation(PATH);
            for (String verb : List.of("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS")) {
                endpoint |= custom.hasAnnotation(DotName.createSimple("jakarta.ws.rs." + verb));
            }
            if (!endpoint) {
                continue;
            }
            if (!Modifier.isPublic(custom.flags()) || Modifier.isStatic(custom.flags())) {
                throw new IllegalStateException("Custom REST method must be public and non-static: " + custom);
            }
            MethodDescriptor original = MethodDescriptor.of(custom);
            MethodCreator method = creator.getMethodCreator(custom.name(), original.getReturnType(),
                    (Object[]) original.getParameterTypes());
            if (custom.requiresGenericSignature()) {
                method.setSignature(custom.genericSignature(name -> null));
            }
            for (AnnotationInstance annotation : custom.declaredAnnotations()) {
                String name = annotation.name().toString();
                if (name.startsWith("jakarta.ws.rs.") || name.startsWith("org.jboss.resteasy.reactive.")
                        || name.startsWith("org.eclipse.microprofile.openapi.annotations.")
                        || name.startsWith("jakarta.annotation.security.")
                        || name.startsWith("io.quarkus.security.")) {
                    method.addAnnotation(annotation);
                }
            }
            String[] names = new String[custom.parametersCount()];
            io.quarkus.gizmo.ResultHandle[] arguments = new io.quarkus.gizmo.ResultHandle[names.length];
            for (int i = 0; i < names.length; i++) {
                names[i] = custom.parameterName(i);
                arguments[i] = method.getMethodParam(i);
                for (AnnotationInstance annotation : custom.parameters().get(i).declaredAnnotations()) {
                    method.getParameterAnnotations(i).addAnnotation(annotation);
                }
            }
            method.setParameterNames(names);
            for (Type exception : custom.exceptions()) {
                method.addException(exception.name().toString());
            }
            var resource = method.readInstanceField(userResourceField, method.getThis());
            var result = method.invokeVirtualMethod(original, resource, arguments);
            if (original.getReturnType().equals("V")) {
                method.returnVoid();
            } else {
                method.returnValue(result);
            }
        }
    }

    private void generateQueryableMethods(ClassCreator creator, io.quarkus.gizmo.FieldDescriptor userResourceField,
            io.quarkus.gizmo.FieldDescriptor defaultsField, String entityName,
            String idType, Set<String> customRoutes, Set<String> overrides, ClassInfo resourceClass) {
        if (overrides.contains("create") && !customRoutes.contains("create")) {
            generateResourceMethod(creator, userResourceField, defaultsField, entityName, idType,
                    "create", POST.class, null, true, QueryableOperation.CREATE, resourceClass);
        }
        if (overrides.contains("update") && !customRoutes.contains("update")) {
            generateResourceMethod(creator, userResourceField, defaultsField, entityName, idType,
                    "update", PUT.class, "{id}", true, QueryableOperation.UPDATE, resourceClass);
        }
        if (overrides.contains("delete") && !customRoutes.contains("delete")) {
            generateResourceMethod(creator, userResourceField, defaultsField, entityName, idType,
                    "delete", DELETE.class, "{id}", false, QueryableOperation.DELETE, resourceClass);
        }
        if (overrides.contains("get") && !customRoutes.contains("get")) {
            generateResourceMethod(creator, userResourceField, defaultsField, entityName, idType,
                    "get", GET.class, "{id}", false, QueryableOperation.FETCH, resourceClass);
        }
    }

    private void generateResourceMethod(ClassCreator creator, io.quarkus.gizmo.FieldDescriptor userResourceField,
            io.quarkus.gizmo.FieldDescriptor defaultsField, String entityName,
            String idType, String operation, Class<?> httpMethod, String path, boolean hasEntity,
            QueryableOperation queryableOperation, ClassInfo resourceClass) {
        List<String> parameterTypes = new ArrayList<>();
        List<String> parameterNames = new ArrayList<>();
        if (hasEntity) {
            parameterTypes.add(entityName);
            parameterNames.add("entity");
        }
        if (path != null) {
            parameterTypes.add(idType);
            parameterNames.add("id");
        }
        parameterTypes.add(UriInfo.class.getName());
        parameterNames.add("uriInfo");
        parameterTypes.add(HttpHeaders.class.getName());
        parameterNames.add("headers");
        parameterTypes.add(SecurityContext.class.getName());
        parameterNames.add("securityContext");

        MethodCreator method = creator.getMethodCreator(operation, Response.class.getName(),
                parameterTypes.toArray(String[]::new));
        copyOverrideAnnotations(method, resourceClass, operation);
        method.setParameterNames(parameterNames.toArray(String[]::new));
        method.addAnnotation(httpMethod);
        method.addAnnotation(Produces.class).addValue("value", new String[] { MediaType.APPLICATION_JSON });
        if (hasEntity) {
            method.addAnnotation(Consumes.class).addValue("value", new String[] { MediaType.APPLICATION_JSON });
        }
        if (path != null) {
            method.addAnnotation(Path.class).addValue("value", path);
        }
        int parameterIndex = 0;
        if (hasEntity) {
            parameterIndex++;
        }
        if (path != null) {
            method.getParameterAnnotations(parameterIndex++).addAnnotation(PathParam.class).addValue("value", "id");
        }
        method.getParameterAnnotations(parameterIndex++).addAnnotation(jakarta.ws.rs.core.Context.class);
        method.getParameterAnnotations(parameterIndex++).addAnnotation(jakarta.ws.rs.core.Context.class);
        method.getParameterAnnotations(parameterIndex).addAnnotation(jakarta.ws.rs.core.Context.class);

        var uriInfo = method.getMethodParam(parameterTypes.size() - 3);
        var headers = method.getMethodParam(parameterTypes.size() - 2);
        var securityContext = method.getMethodParam(parameterTypes.size() - 1);
        var entity = hasEntity ? method.getMethodParam(0) : method.loadNull();
        var id = path == null ? method.loadNull() : method.getMethodParam(hasEntity ? 1 : 0);
        var context = method.invokeVirtualMethod(
                MethodDescriptor.ofMethod("io.quarkiverse.queryable.runtime.QueryableGeneratedResource",
                        "context", "io.quarkiverse.queryable.runtime.QueryableContext",
                        "io.quarkiverse.queryable.runtime.QueryableOperation", Object.class.getName(),
                        Object.class.getName(), UriInfo.class.getName(), HttpHeaders.class.getName(),
                        SecurityContext.class.getName(),
                        "io.quarkiverse.queryable.runtime.QueryableDefaultOperations"),
                method.getThis(), method.load(queryableOperation), entity, id, uriInfo, headers, securityContext,
                method.readInstanceField(defaultsField, method.getThis()));
        var resource = method.readInstanceField(userResourceField, method.getThis());
        MethodDescriptor descriptor = switch (queryableOperation) {
            case CREATE -> MethodDescriptor.ofMethod(QUERYABLE_RESOURCE.toString(), "create",
                    Response.class, Object.class, io.quarkiverse.queryable.runtime.QueryableContext.class);
            case UPDATE -> MethodDescriptor.ofMethod(QUERYABLE_RESOURCE.toString(), "update",
                    Response.class, Object.class, Object.class, io.quarkiverse.queryable.runtime.QueryableContext.class);
            case DELETE -> MethodDescriptor.ofMethod(QUERYABLE_RESOURCE.toString(), "delete",
                    Response.class, Object.class, io.quarkiverse.queryable.runtime.QueryableContext.class);
            case FETCH -> MethodDescriptor.ofMethod(QUERYABLE_RESOURCE.toString(), "get",
                    Response.class, Object.class, io.quarkiverse.queryable.runtime.QueryableContext.class);
            case LIST -> throw new IllegalArgumentException("List is generated separately");
        };
        if (queryableOperation == QueryableOperation.CREATE) {
            method.returnValue(method.invokeInterfaceMethod(descriptor, resource, entity, context));
        } else if (queryableOperation == QueryableOperation.UPDATE) {
            method.returnValue(method.invokeInterfaceMethod(descriptor, resource, id, entity, context));
        } else {
            method.returnValue(method.invokeInterfaceMethod(descriptor, resource, id, context));
        }
    }

    private record QueryableResourceTypes(String entityName, String idName) {
    }

    private void generateRestDataAdapter(ClassOutput output, String adapterName, String entityName) {
        try (ClassCreator creator = ClassCreator.builder()
                .classOutput(output)
                .className(adapterName)
                .superClass("io.quarkiverse.queryable.runtime.QueryablePanacheAdapter")
                .build()) {
            creator.addAnnotation(jakarta.enterprise.context.ApplicationScoped.class);
            MethodCreator constructor = creator.getMethodCreator("<init>", void.class);
            constructor.invokeSpecialMethod(
                    MethodDescriptor.ofConstructor(
                            "io.quarkiverse.queryable.runtime.QueryablePanacheAdapter", Class.class),
                    constructor.getThis(), constructor.loadClass(entityName));
            constructor.returnVoid();
        }
    }

    private String idType(IndexView index, ClassInfo entity) {
        ClassInfo current = entity;
        while (current != null) {
            for (FieldInfo field : current.fields()) {
                if (field.hasAnnotation(ID)) {
                    return field.type().name().toString();
                }
            }
            if (current.superName() == null) {
                break;
            }
            current = index.getClassByName(current.superName());
        }
        throw new IllegalStateException("No @Id field found for " + entity.name());
    }

    private void createListMethod(ClassCreator creator, List<String> queryParameters,
            io.quarkus.gizmo.FieldDescriptor userResourceField, io.quarkus.gizmo.FieldDescriptor defaultsField,
            ClassInfo resourceClass) {
        List<Class<?>> parameterTypes = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<String> defaults = new ArrayList<>();
        addParameter(parameterTypes, names, defaults, "startRow", String.class, "0");
        addParameter(parameterTypes, names, defaults, "pageSize", String.class, "10");
        addParameter(parameterTypes, names, defaults, "orderBy", String.class, null);
        parameterTypes.add(UriInfo.class);
        names.add("uriInfo");
        defaults.add(null);
        if (userResourceField != null) {
            parameterTypes.add(HttpHeaders.class);
            names.add("headers");
            defaults.add(null);
            parameterTypes.add(SecurityContext.class);
            names.add("securityContext");
            defaults.add(null);
        }

        MethodCreator method = creator.getMethodCreator(
                "list", Response.class, parameterTypes.toArray(Class<?>[]::new));
        if (resourceClass != null) {
            copyOverrideAnnotations(method, resourceClass, "list");
        }
        method.addAnnotation(GET.class);
        method.addAnnotation(Produces.class).addValue("value", new String[] { MediaType.APPLICATION_JSON });
        AnnotationCreator[] documentedParameters = queryParameters.stream()
                .map(name -> AnnotationCreator.of("org.eclipse.microprofile.openapi.annotations.parameters.Parameter")
                        .add("name", name)
                        .add("in", AnnotationValue.createEnumValue("in",
                                DotName.createSimple("org.eclipse.microprofile.openapi.annotations.enums.ParameterIn"),
                                "QUERY"))
                        .add("schema", AnnotationCreator.of("org.eclipse.microprofile.openapi.annotations.media.Schema")
                                .add("implementation", String.class)))
                .toArray(AnnotationCreator[]::new);
        method.addAnnotation("org.eclipse.microprofile.openapi.annotations.parameters.Parameters")
                .addValue("value", documentedParameters);
        for (int index = 0; index < names.size(); index++) {
            if ("uriInfo".equals(names.get(index)) || "headers".equals(names.get(index))
                    || "securityContext".equals(names.get(index))) {
                method.getParameterAnnotations(index).addAnnotation(Context.class);
                continue;
            }

            method.getParameterAnnotations(index).addAnnotation(QueryParam.class)
                    .addValue("value", names.get(index));
            if (defaults.get(index) != null) {
                method.getParameterAnnotations(index).addAnnotation(DefaultValue.class)
                        .addValue("value", defaults.get(index));
            }
        }
        var uriInfo = method.getMethodParam(userResourceField == null ? names.size() - 1 : names.size() - 3);
        if (userResourceField == null) {
            method.returnValue(method.invokeSpecialMethod(
                    MethodDescriptor.ofMethod(
                            "io.quarkiverse.queryable.runtime.QueryableGeneratedResource",
                            "listInternal", Response.class, UriInfo.class),
                    method.getThis(), uriInfo));
        } else {
            var context = method.invokeVirtualMethod(
                    MethodDescriptor.ofMethod("io.quarkiverse.queryable.runtime.QueryableGeneratedResource",
                            "context", "io.quarkiverse.queryable.runtime.QueryableContext",
                            "io.quarkiverse.queryable.runtime.QueryableOperation", Object.class.getName(),
                            Object.class.getName(), UriInfo.class.getName(), HttpHeaders.class.getName(),
                            SecurityContext.class.getName(),
                            "io.quarkiverse.queryable.runtime.QueryableDefaultOperations"),
                    method.getThis(), method.load(QueryableOperation.LIST), method.loadNull(), method.loadNull(), uriInfo,
                    method.getMethodParam(names.size() - 2), method.getMethodParam(names.size() - 1),
                    method.readInstanceField(defaultsField, method.getThis()));
            var resource = method.readInstanceField(userResourceField, method.getThis());
            method.returnValue(method.invokeInterfaceMethod(
                    MethodDescriptor.ofMethod(QUERYABLE_RESOURCE.toString(), "list",
                            Response.class, io.quarkiverse.queryable.runtime.QueryableContext.class),
                    resource, context));
        }
    }

    private void copyOverrideAnnotations(MethodCreator generated, ClassInfo resourceClass, String operation) {
        int parameterCount = operation.equals("list") ? 1 : operation.equals("update") ? 3 : 2;
        for (MethodInfo method : resourceClass.methods()) {
            if (!method.name().equals(operation) || method.parametersCount() != parameterCount
                    || !method.parameterType(parameterCount - 1).name()
                            .equals(DotName.createSimple("io.quarkiverse.queryable.runtime.QueryableContext"))) {
                continue;
            }
            for (AnnotationInstance annotation : method.declaredAnnotations()) {
                String name = annotation.name().toString();
                if (name.startsWith("jakarta.annotation.security.") || name.startsWith("io.quarkus.security.")
                        || (name.startsWith("org.eclipse.microprofile.openapi.annotations.")
                                && !name.equals("org.eclipse.microprofile.openapi.annotations.parameters.Parameters"))) {
                    generated.addAnnotation(annotation);
                }
            }
        }
    }

    private List<String> queryParameters(ClassInfo entity, IndexView index) {
        Set<String> result = new LinkedHashSet<>();
        Set<String> protectedParameters = new LinkedHashSet<>();
        List<FieldInfo> fields = new ArrayList<>();
        for (ClassInfo current = entity; current != null; current = index.getClassByName(current.superName())) {
            fields.addAll(current.fields());
            if (current.superName() == null) {
                break;
            }
        }
        for (ClassInfo current = entity; current != null; current = index.getClassByName(current.superName())) {
            List<AnnotationInstance> filters = current.declaredAnnotationsWithRepeatable(Q_FILTER, Q_FILTERS);
            if (!filters.isEmpty()) {
                for (AnnotationInstance filter : filters) {
                    String name = filter.value("queryParam").asString();
                    result.add(name);
                    protectedParameters.add(name);
                }
                break;
            }
            if (current.superName() == null) {
                break;
            }
        }
        for (FieldInfo field : fields) {
            AnnotationInstance logicalDelete = field.annotation(Q_LOGICAL_DELETE);
            if (logicalDelete != null) {
                protectedParameters.add(parameterName(field, logicalDelete, "obj", false));
            }
            AnnotationInstance equal = field.annotation(Q);
            if (equal != null && executeAlways(equal)) {
                protectedParameters.add(parameterName(field, equal, "obj", true));
                String name = fieldName(field, equal);
                protectedParameters.add("not." + name);
                protectedParameters.add("ne." + name);
                for (String operator : COMPARISON_PREFIXES) {
                    protectedParameters.add(operator + "." + name);
                }
            }
            AnnotationInstance like = field.annotation(Q_LIKE);
            if (like != null && executeAlways(like)) {
                protectedParameters.add(parameterName(field, like, "like", false));
                String name = fieldName(field, like);
                protectedParameters.add("notlike." + name);
                protectedParameters.add("ie." + name);
                protectedParameters.add("nie." + name);
            }
        }
        for (FieldInfo field : fields) {
            boolean automatic = (entity.declaredAnnotation(Q) != null || field.declaringClass().declaredAnnotation(Q) != null)
                    && !field.hasAnnotation(Q)
                    && automaticField(field, index);
            if (automatic) {
                addQueryParameter(result, "obj." + field.name(), protectedParameters);
            } else {
                addParameter(result, field, Q, "obj", protectedParameters);
            }
            addParameter(result, field, Q_LIKE, "like", protectedParameters);
            AnnotationInstance like = field.annotation(Q_LIKE);
            if (like != null && !executeAlways(like)) {
                String name = fieldName(field, like);
                addQueryParameter(result, "notlike." + name, protectedParameters);
                addQueryParameter(result, "ie." + name, protectedParameters);
                addQueryParameter(result, "nie." + name, protectedParameters);
            }
            addParameter(result, field, Q_R_LIKE, "rlike", protectedParameters);
            addParameter(result, field, Q_L_LIKE, "llike", protectedParameters);
            addParameter(result, field, Q_LIST, "obj", protectedParameters);
            AnnotationInstance list = field.annotation(Q_LIST);
            if (list != null) {
                addQueryParameter(result, "in." + fieldName(field, list), protectedParameters);
            }
            addParameter(result, field, Q_LIKE_LIST, "like", protectedParameters);
            addParameter(result, field, Q_NIL, "nil", protectedParameters);
            addParameter(result, field, Q_NOT_NIL, "notNil", protectedParameters);
            addParameter(result, field, Q_LOGICAL_DELETE, "obj", protectedParameters);
            if (automatic || field.hasAnnotation(Q) && !executeAlways(field.annotation(Q))) {
                String name = automatic ? field.name() : fieldName(field, field.annotation(Q));
                addQueryParameter(result, "not." + name, protectedParameters);
                addQueryParameter(result, "ne." + name, protectedParameters);
                if (!field.hasAnnotation(ELEMENT_COLLECTION)) {
                    for (String operator : COMPARISON_PREFIXES) {
                        addQueryParameter(result, operator + "." + name, protectedParameters);
                    }
                }
            }
        }
        result.add("fields");
        return List.copyOf(result);
    }

    private boolean automaticField(FieldInfo field, IndexView index) {
        if (Modifier.isStatic(field.flags()) || Modifier.isTransient(field.flags())
                || field.hasAnnotation(TRANSIENT) || field.hasAnnotation(Q_LOGICAL_DELETE)) {
            return false;
        }
        Type type = field.type();
        if (field.hasAnnotation(ELEMENT_COLLECTION)) {
            if (type.kind() != Type.Kind.PARAMETERIZED_TYPE
                    || !Set.of("java.util.Collection", "java.util.List", "java.util.Set").contains(type.name().toString())
                    || type.asParameterizedType().arguments().size() != 1) {
                return false;
            }
            type = type.asParameterizedType().arguments().get(0);
        }
        if (type.kind() != Type.Kind.CLASS && type.kind() != Type.Kind.PRIMITIVE) {
            return false;
        }
        ClassInfo typeInfo = index.getClassByName(type.name());
        boolean enumType = typeInfo != null && (typeInfo.flags() & 0x4000) != 0;
        return QueryableTypes.isScalar(type.name().toString(), enumType);
    }

    private void addParameter(Set<String> result, FieldInfo field, DotName annotationName,
            String defaultPrefix, Set<String> protectedParameters) {
        AnnotationInstance annotation = field.annotation(annotationName);
        if (annotation == null) {
            return;
        }
        if ((annotationName.equals(Q) || annotationName.equals(Q_LIKE)) && executeAlways(annotation)) {
            return;
        }
        String name = parameterName(field, annotation, defaultPrefix, annotationName.equals(Q));
        if (annotationName.equals(Q_LOGICAL_DELETE)) {
            result.add(name);
        } else {
            addQueryParameter(result, name, protectedParameters);
        }
    }

    private void addQueryParameter(Set<String> result, String name, Set<String> protectedParameters) {
        result.add(name);
        if (!protectedParameters.contains(name)) {
            result.add("or." + name);
        }
    }

    private String parameterName(FieldInfo field, AnnotationInstance annotation, String defaultPrefix, boolean equal) {
        org.jboss.jandex.AnnotationValue prefixValue = annotation.value("prefix");
        String prefix = prefixValue == null ? defaultPrefix : prefixValue.asString();
        String name = fieldName(field, annotation);
        return equal || !prefix.isBlank() ? prefix + "." + name : name;
    }

    private String fieldName(FieldInfo field, AnnotationInstance annotation) {
        org.jboss.jandex.AnnotationValue nameValue = annotation.value("name");
        String name = nameValue == null ? null : nameValue.asString();
        return name == null || name.isBlank() ? field.name() : name;
    }

    private boolean executeAlways(AnnotationInstance annotation) {
        org.jboss.jandex.AnnotationValue options = annotation.value("options");
        return options != null && Arrays.asList(options.asEnumArray()).contains("EXECUTE_ALWAYS");
    }

    private static void addParameter(List<Class<?>> types, List<String> names, List<String> defaults,
            String name, Class<?> type, String defaultValue) {
        types.add(type);
        names.add(name);
        defaults.add(defaultValue);
    }
}
