# Feature Specification: Gestión de estaciones de carga de vehículos eléctricos

**Feature Branch**: `001-gestion-cargadores-ev`

**Created**: 2026-12-09

**Status**: Draft

**Input**: User description: "Quiero una API REST para gestionar estaciones de carga de vehículos eléctricos. Un operador puede registrar, listar, ver, actualizar y dar de baja cargadores. Cada cargador tiene un código único, nombre, ubicación, potencia en kW, tipo de conector y estado (disponible, cargando, fuera de servicio). Un usuario puede iniciar y finalizar una sesión de carga en un cargador disponible. Al finalizar, se registra la energía entregada en kWh y la duración. No se puede iniciar una sesión en un cargador que no esté disponible. Hay dos roles: ADMIN puede gestionar cargadores; OPERADOR solo puede consultar cargadores y gestionar sesiones. Los errores deben devolver mensajes claros y códigos HTTP correctos. Se debe poder consultar el historial de sesiones de un cargador con paginación."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Administrar el catálogo de cargadores (Priority: P1)

Un administrador registra los cargadores de la red con su código único, nombre, ubicación, potencia, tipo de conector y estado; puede listarlos, ver el detalle de uno, actualizar sus datos y darlos de baja cuando dejan de operar.

**Why this priority**: Sin cargadores registrados no hay nada sobre lo que operar; es la base de todo el sistema y por sí solo ya permite tener un inventario de la red.

**Independent Test**: Un ADMIN crea un cargador, lo lista, lo consulta, lo modifica y lo da de baja; cada paso devuelve el resultado esperado sin depender de las sesiones de carga.

**Acceptance Scenarios**:

1. **Given** un ADMIN autenticado, **When** registra un cargador con datos válidos y un código no usado, **Then** el cargador queda creado con estado "disponible" (si no se indica otro) y se devuelve con su identificador.
2. **Given** un cargador con código "CHG-001" ya registrado, **When** un ADMIN intenta registrar otro con el mismo código, **Then** la operación se rechaza indicando que el código ya existe (conflicto).
3. **Given** un ADMIN autenticado, **When** envía datos inválidos (potencia negativa o cero, nombre vacío, tipo de conector desconocido), **Then** la operación se rechaza indicando cada campo inválido y el motivo.
4. **Given** cargadores registrados, **When** un ADMIN u OPERADOR lista los cargadores, **Then** obtiene una lista paginada de cargadores activos (no dados de baja).
5. **Given** un cargador existente, **When** un ADMIN actualiza su nombre, ubicación, potencia, conector o estado, **Then** los cambios quedan guardados y se devuelven.
6. **Given** un cargador sin sesión en curso, **When** un ADMIN lo da de baja, **Then** deja de aparecer en el listado y no admite nuevas sesiones, pero su historial de sesiones se conserva.
7. **Given** un identificador inexistente, **When** se consulta, actualiza o da de baja, **Then** se responde que el cargador no fue encontrado.

---

### User Story 2 - Iniciar y finalizar sesiones de carga (Priority: P1)

Un operador inicia una sesión de carga en un cargador disponible; mientras dura, el cargador queda en estado "cargando". Al finalizar la sesión se registra la energía entregada (kWh) y la duración, y el cargador vuelve a "disponible".

**Why this priority**: Es la operación de negocio principal de la red de carga y la razón de existir del sistema.

**Independent Test**: Con un cargador disponible, un OPERADOR inicia una sesión, verifica que el cargador pasa a "cargando", la finaliza indicando kWh y verifica la duración registrada y que el cargador vuelve a "disponible".

**Acceptance Scenarios**:

1. **Given** un cargador en estado "disponible", **When** un OPERADOR inicia una sesión, **Then** se crea una sesión "en curso" con hora de inicio y el cargador pasa a "cargando".
2. **Given** un cargador en estado "cargando" o "fuera de servicio", **When** se intenta iniciar una sesión, **Then** la operación se rechaza indicando que el cargador no está disponible (conflicto).
3. **Given** una sesión en curso, **When** el OPERADOR la finaliza indicando la energía entregada en kWh, **Then** la sesión queda "finalizada" con hora de fin, energía y duración calculada, y el cargador vuelve a "disponible".
4. **Given** una sesión ya finalizada, **When** se intenta finalizar de nuevo, **Then** la operación se rechaza indicando que la sesión ya está finalizada (conflicto).
5. **Given** una sesión en curso, **When** se intenta finalizar con energía negativa o sin indicar energía, **Then** la operación se rechaza por datos inválidos.

---

### User Story 3 - Control de acceso por roles (Priority: P1)

El sistema distingue dos roles. ADMIN gestiona cargadores (alta, modificación, baja) y puede hacer todo lo que hace un OPERADOR. OPERADOR solo consulta cargadores y gestiona sesiones de carga.

**Why this priority**: Evita que personal sin permisos altere el inventario de la red; es una exigencia explícita del negocio.

**Independent Test**: Con credenciales de OPERADOR se intenta crear, modificar y dar de baja un cargador (todo rechazado por falta de permisos) y se consulta un cargador (permitido). Sin credenciales, cualquier operación se rechaza por falta de autenticación.

**Acceptance Scenarios**:

1. **Given** un usuario sin autenticar, **When** llama a cualquier operación protegida, **Then** se rechaza indicando que se requiere autenticación.
2. **Given** un OPERADOR autenticado, **When** intenta crear, actualizar o dar de baja un cargador, **Then** se rechaza indicando que no tiene permisos.
3. **Given** un OPERADOR autenticado, **When** lista o consulta cargadores, inicia o finaliza sesiones, **Then** la operación se permite.
4. **Given** credenciales incorrectas, **When** se intenta obtener un token de acceso, **Then** se rechaza indicando credenciales inválidas.

---

### User Story 4 - Historial paginado de sesiones de un cargador (Priority: P2)

Un ADMIN u OPERADOR consulta el historial de sesiones de un cargador concreto, paginado y ordenado de la más reciente a la más antigua.

**Why this priority**: Aporta trazabilidad y base para reportes, pero el sistema es útil sin él.

**Independent Test**: Con un cargador que tiene varias sesiones, se pide la página 0 de tamaño 2 y se obtienen 2 sesiones, el total de elementos y el total de páginas.

**Acceptance Scenarios**:

1. **Given** un cargador con 5 sesiones, **When** se consulta la página 0 con tamaño 2, **Then** se devuelven las 2 sesiones más recientes, con total de elementos 5 y total de páginas 3.
2. **Given** un cargador sin sesiones, **When** se consulta el historial, **Then** se devuelve una página vacía (no un error).
3. **Given** un cargador inexistente, **When** se consulta su historial, **Then** se responde que el cargador no fue encontrado.
4. **Given** parámetros de paginación inválidos (página negativa o tamaño mayor a 100), **When** se consulta, **Then** se rechaza indicando el parámetro inválido.

---

### Edge Cases

- Dos peticiones intentan iniciar sesión simultáneamente en el mismo cargador disponible: solo una debe tener éxito; la otra recibe conflicto.
- Se intenta dar de baja un cargador con una sesión en curso: se rechaza (conflicto) hasta que la sesión se finalice.
- Un ADMIN cambia manualmente el estado a "cargando": no está permitido; ese estado solo lo asigna el sistema al iniciar una sesión.
- Un ADMIN pone "fuera de servicio" un cargador con sesión en curso: se rechaza (conflicto).
- Se intenta iniciar sesión en un cargador dado de baja: se responde que no fue encontrado.
- Cuerpo de petición mal formado (JSON inválido): se rechaza como petición inválida con mensaje claro.
- Se intenta registrar un cargador reutilizando el código de uno dado de baja: se rechaza; los códigos son únicos para siempre.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST permitir a un ADMIN registrar un cargador con: código único, nombre, ubicación, potencia en kW, tipo de conector y estado inicial opcional ("disponible" por defecto; "cargando" no se admite).
- **FR-002**: El sistema MUST rechazar un código de cargador ya existente (incluidos los dados de baja).
- **FR-003**: El sistema MUST validar: código no vacío (máx. 50 caracteres, letras, números y guiones), nombre no vacío (máx. 100), ubicación no vacía (máx. 255), potencia > 0 y ≤ 1000 kW, tipo de conector dentro de un catálogo cerrado (Tipo 1, Tipo 2, CCS1, CCS2, CHAdeMO, GB/T, Tesla/NACS).
- **FR-004**: El sistema MUST permitir a ADMIN y OPERADOR listar cargadores activos de forma paginada y ver el detalle de un cargador por su identificador.
- **FR-005**: El sistema MUST permitir a un ADMIN actualizar nombre, ubicación, potencia, tipo de conector y estado ("disponible" o "fuera de servicio") de un cargador. El código no es modificable.
- **FR-006**: El sistema MUST permitir a un ADMIN dar de baja (baja lógica) un cargador sin sesión en curso, conservando su historial.
- **FR-007**: El sistema MUST permitir a ADMIN y OPERADOR iniciar una sesión de carga solo en un cargador "disponible" y activo; el cargador pasa a "cargando".
- **FR-008**: El sistema MUST permitir finalizar una sesión en curso indicando la energía entregada en kWh (≥ 0, máx. 3 decimales); registra hora de fin y duración, y el cargador vuelve a "disponible".
- **FR-009**: El sistema MUST garantizar como máximo una sesión en curso por cargador, incluso ante peticiones concurrentes.
- **FR-010**: El sistema MUST permitir consultar el historial de sesiones de un cargador, paginado (tamaño por defecto 20, máximo 100), ordenado por hora de inicio descendente, incluyendo total de elementos y de páginas.
- **FR-011**: El sistema MUST exigir autenticación para todas las operaciones de negocio y emitir un token de acceso con el rol del usuario tras validar sus credenciales.
- **FR-012**: El sistema MUST restringir el alta, modificación y baja de cargadores al rol ADMIN.
- **FR-013**: El sistema MUST responder a cada error con un formato uniforme que incluya código de estado, título, detalle legible y, en errores de validación, la lista de campos inválidos. Códigos: 400 datos inválidos, 401 no autenticado, 403 sin permisos, 404 no encontrado, 409 conflicto de estado o duplicado, 500 error inesperado (sin exponer detalles internos).
- **FR-014**: El sistema MUST ofrecer documentación interactiva de todas sus operaciones, con descripción y ejemplos.

### Key Entities

- **Cargador**: Punto de carga de la red. Atributos: identificador, código único, nombre, ubicación, potencia (kW), tipo de conector, estado (disponible, cargando, fuera de servicio), indicador de activo/baja, fechas de creación y actualización.
- **Sesión de carga**: Uso de un cargador. Atributos: identificador, cargador asociado, estado (en curso, finalizada), hora de inicio, hora de fin, energía entregada (kWh), duración. Un cargador tiene muchas sesiones; como máximo una en curso.
- **Usuario**: Persona que accede al sistema con un rol (ADMIN u OPERADOR).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un ADMIN puede registrar un cargador nuevo en menos de 1 minuto usando la documentación interactiva.
- **SC-002**: El 100% de los intentos de iniciar sesión en un cargador no disponible se rechazan; nunca existen dos sesiones en curso para el mismo cargador.
- **SC-003**: El 100% de las operaciones de gestión de cargadores realizadas por un OPERADOR se rechazan por falta de permisos.
- **SC-004**: El 100% de los errores devuelven el formato uniforme con un mensaje que permite al usuario entender y corregir el problema sin consultar al equipo técnico.
- **SC-005**: La consulta de una página de historial responde en menos de 1 segundo para cargadores con hasta 10.000 sesiones.
- **SC-006**: Cada operación disponible aparece en la documentación interactiva con descripción y al menos un ejemplo.

## Assumptions

- El "usuario" que inicia y finaliza sesiones es personal con rol OPERADOR o ADMIN; los conductores no acceden directamente al sistema en esta versión.
- ADMIN tiene todos los permisos de OPERADOR además de la gestión de cargadores.
- La gestión de usuarios (alta, cambio de contraseña) está fuera de alcance: se parte de usuarios precargados (un ADMIN y un OPERADOR) configurables por entorno.
- "Dar de baja" es una baja lógica: el cargador deja de estar operativo y visible en listados, pero su historial se conserva para auditoría.
- La energía entregada la informa quien finaliza la sesión (no hay integración con hardware de medición en esta versión).
- La duración se calcula como la diferencia entre hora de fin e inicio, en segundos; todas las horas se registran en UTC.
- No hay facturación ni cálculo de costes en esta versión.
