@param edu.unam.talleres.dto.FormularioEdicion formulario

@template.layout.marco(
        contenido = @`
        <h1>Editar un taller</h1>

        @if(formulario.mensaje() != null)
        <p class="alert alert-success">${formulario.mensaje()}</p>
        @endif
        @if(formulario.error() != null)
        <p class="alert alert-danger">${formulario.error()}</p>
        @endif

        @if(formulario.talleres().isEmpty())
        <p class="alert alert-info">No hay talleres para editar.</p>
        @else
        <form method="get" action="/talleres/editar">
            <div class="mb-3">
                <label class="form-label" for="tallerId">Taller</label>
                <select class="form-select" id="tallerId" name="tallerId">
                    @for(var taller : formulario.talleres())
                    @if(taller.id().toString().equals(formulario.tallerId()))
                    <option value="${taller.id()}" selected>${taller.nombre()}</option>
                    @else
                    <option value="${taller.id()}">${taller.nombre()}</option>
                    @endif
                    @endfor
                </select>
            </div>
            <button class="btn btn-primary" type="submit">Elegir taller</button>
        </form>
        @endif

        @if(formulario.editando())
        <h2 class="mt-4">Datos del taller</h2>
        <form method="post" action="/talleres/editar">
            <input type="hidden" name="tallerId" value="${formulario.tallerId()}"/>
            <div class="mb-3">
                <label class="form-label" for="nombre">Nombre</label>
                <input class="form-control" id="nombre" name="nombre" type="text" value="${formulario.nombre()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="fecha">Fecha de inicio</label>
                <input class="form-control" id="fecha" name="fecha" type="text" placeholder="dd/mm/aaaa" value="${formulario.fecha()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="fechaLimite">Fecha límite de inscripción</label>
                <input class="form-control" id="fechaLimite" name="fechaLimite" type="text" placeholder="dd/mm/aaaa" value="${formulario.fechaLimite()}"/>
            </div>
            <div class="mb-3">
                <label class="form-label" for="cupo">Cupo</label>
                <input class="form-control" id="cupo" name="cupo" type="text" value="${formulario.cupo()}"/>
            </div>
            <button class="btn btn-primary" type="submit">Guardar cambios</button>
            <a class="btn btn-outline-secondary" href="/talleres/editar">Descartar cambios</a>
        </form>
        @endif
        `,
        activo = "editar"
)
