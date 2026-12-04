# 4.0.5 release notes

- Customize individual CRUD endpoints with `@QRs` and
  `QueryableResource<Entity, ID>`, or define additional JAX-RS routes.
- Access request context and delegate once to the standard implementation with
  `proceed()`. Resource classes can also declare REST lifecycle callbacks.
- Group generated and custom endpoints by entity or explicit OpenAPI `@Tag`.
- Document multipart uploads, scalar-ID related routes, security and validation.
