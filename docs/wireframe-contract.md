# Contrato Wireframe

- Estados:
    Carga: mostrar los skeletons mientras se consiguen los datos
    Vacío (0/4): mostrar el First Steps y botón para la creación de su primer registro además de los 3 KPIs a 0 y la lista de pagos con su CTA para añadir uno
    Parcial (1-3/4): mostrar los datos que sí que hay y el resto un 0 además del botón para la creación del registro
    Con datos (4/4): mostrar los datos de cada uno
    Error: mostrar un mensaje de error que el usuario sea capaz de entender con su botón de reintentar, clasificar errores en locales (falla un bloque (reintentar ese bloque)) y globales (falla el resumen/sesión (reintentar todo))
    Éxito: confirmación al hacer distintas acciones como crear un cliente
    Permisos: error 403, se pondrá un mensaje específico “No tienes permiso…” y la acción volver

- Bloques:
    First Steps (primeros pasos): al conseguir el estado Con datos (4/4) desaparece, una vez que consigues ese estado el First Steps no vuelve, habrá un texto de “Empezar por el primer paso” con una CTA para registrar el primer dato, los pasos completados desaparecen; solo se muestra el siguiente; al 4/4 desaparece el bloque.
        -First Steps tendría los siguientes pasos:— Crear plan, Añadir cliente, Crear suscripción, Registrar pago, según se vayan completando se actualizará el 0/4 al número de pasos completos
    3 KPIs: 1 por dato (excluyendo los pagos), los KPIs serían 
        - Clientes activos = Clientes que estén ACTIVE y que cumplan deleted_at IS NULL
        - MRR = precio mensualizado de suscripciones ACTIVE (mensual = precio; trimestral /3; anual /12) y sin PAST_DUE
        - Próximos vencimientos = suscripciones con next_billing_date en 7 días o menos que estén ACTIVE, si el estado es vacío se verá un 0
    Dependencias: los planes y clientes son independientes entre sí, pero la suscripción no, esta requiere ambos y el pago requiere una suscripción
    Lista de pagos: últimos 5; en vacío, mensaje + CTA “Registrar pago”. Para guardar un pago se requiere una suscripción: si no hay ninguna (aunque el tenant ya esté en 4/4), el CTA muestra “Primero crea una suscripción” y el enlace para crearla; el backend lo valida.

- Roles (la propia UI solo muestra lo permitido por el rol, esto es comprobado por el backend):
    OWNER: todo, incluidos usuarios, Ajustes y auditoría.
    MANAGER: gestión de clientes, planes, suscripciones y registra pagos; sin auditoría ni Ajustes
    STAFF: consulta clientes, planes, suscripciones, dashboard y registra pagos sin auditoría ni Ajustes
    *En un tenant vacío, STAFF no ve los CTAs de First Steps.*

- Demo:
    Si el tenant cumple la condición is_demo se pone un banner persistente con el tenant.name, el estado de la demo es Con datos (4/4)
    Banner: el banner seguiría lo siguiente: "Entorno de demostración" + tenant.name, este banner solo sale si el tenant is_demo se cumple
    Acceso datos Demo: la demo contará con 20-30 clientes, 3-4 planes, además de suscripciones y pagos y el estado Con datos (4/4), pero solo se podrá acceder con unas credenciales específicas
    Esta demo se restablece periódicamente, los cambios no son permanentes