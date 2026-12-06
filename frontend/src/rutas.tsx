// Las rutas de la SPA (ADR-019): el inicio de sesión es público; lo demás va dentro del marco y
// protegido (D-50). Cada historia agrega sus rutas como hijas del marco.
import { Acuses } from './pantallas/acuses/Acuses';
import type { RouteObject } from 'react-router';
import { Marco } from './navegacion/Marco';
import { IniciarSesion } from './pantallas/IniciarSesion';
import { InicioSegunPermisos } from './pantallas/InicioSegunPermisos';
import { NoEncontrada } from './pantallas/NoEncontrada';
import { Normativa } from './pantallas/normativa/Normativa';
import { Carreras } from './pantallas/carreras/Carreras';
import { Estructura } from './pantallas/estructura/Estructura';
import { Cargos } from './pantallas/cargos/Cargos';
import { Docentes } from './pantallas/docentes/Docentes';
import { Proyectos } from './pantallas/proyectos/Proyectos';
import { Actividades } from './pantallas/actividades/Actividades';
import { Bitacora } from './pantallas/bitacora/Bitacora';
import { Consolidado } from './pantallas/consolidado/Consolidado';
import { FirmasPendientes } from './pantallas/firmas/FirmasPendientes';
import { Flujo } from './pantallas/flujo/Flujo';
import { Resolucion } from './pantallas/resolucion/Resolucion';
import { EstadoDelPeriodo } from './pantallas/estado-del-periodo/EstadoDelPeriodo';
import { TableroDiferido } from './pantallas/tablero/TableroDiferido';
import { Inconsistencias } from './pantallas/inconsistencias/Inconsistencias';
import { Oferta } from './pantallas/oferta/Oferta';
import { Plantillas } from './pantallas/plantillas/Plantillas';
import { Preparacion } from './pantallas/preparacion/Preparacion';
import { MiDistributivo } from './pantallas/mi-distributivo/MiDistributivo';
import { Reportes } from './pantallas/reportes/Reportes';
import { Siga } from './pantallas/siga/Siga';
import { Periodos } from './pantallas/periodos/Periodos';
import { Roles } from './pantallas/roles/Roles';
import { RutaConPermiso } from './sesion/RutaConPermiso';
import { RutaProtegida } from './sesion/RutaProtegida';
import {
  DESCARGA_DE_PLANTILLAS,
  ESTADO_DEL_PERIODO,
  EXPORTACION_A_SIGA,
  PREPARACION_DEL_PERIODO,
  LECTURA_DE_LA_ESTRUCTURA,
  LECTURA_DE_LA_OFERTA,
  LECTURA_DE_LOS_DOCENTES,
  LECTURA_DE_LOS_PROYECTOS,
  FIRMA_DEL_DISTRIBUTIVO,
  RESOLUCION_DEL_OCS,
  LECTURA_DEL_FLUJO,
  LECTURA_DEL_PANEL,
} from './sesion/funcionalidades';

export const rutasDeLaSpa: RouteObject[] = [
  { path: '/iniciar-sesion', element: <IniciarSesion /> },
  {
    element: (
      <RutaProtegida>
        <Marco />
      </RutaProtegida>
    ),
    children: [
      { index: true, element: <InicioSegunPermisos /> },
      {
        path: 'roles',
        element: (
          <RutaConPermiso funcionalidad="USUARIOS_ROLES" tipo="LECTURA">
            <Roles />
          </RutaConPermiso>
        ),
      },
      {
        path: 'normativa',
        element: (
          <RutaConPermiso funcionalidad="PARAMETROS" tipo="LECTURA">
            <Normativa />
          </RutaConPermiso>
        ),
      },
      {
        path: 'periodos',
        element: (
          <RutaConPermiso funcionalidad="DISTRIBUTIVO" tipo="LECTURA">
            <Periodos />
          </RutaConPermiso>
        ),
      },
      {
        path: 'estado-del-periodo',
        element: (
          <RutaConPermiso cualquieraDe={ESTADO_DEL_PERIODO}>
            <EstadoDelPeriodo />
          </RutaConPermiso>
        ),
      },
      {
        path: 'tablero',
        element: (
          <RutaConPermiso cualquieraDe={ESTADO_DEL_PERIODO}>
            <TableroDiferido />
          </RutaConPermiso>
        ),
      },
      {
        path: 'estructura',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LA_ESTRUCTURA}>
            <Estructura />
          </RutaConPermiso>
        ),
      },
      {
        path: 'carreras',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LA_ESTRUCTURA}>
            <Carreras />
          </RutaConPermiso>
        ),
      },
      {
        path: 'inconsistencias',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DEL_PANEL}>
            <Inconsistencias />
          </RutaConPermiso>
        ),
      },
      {
        path: 'flujo',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DEL_FLUJO}>
            <Flujo />
          </RutaConPermiso>
        ),
      },
      {
        path: 'resolucion-ocs',
        element: (
          <RutaConPermiso cualquieraDe={RESOLUCION_DEL_OCS}>
            <Resolucion />
          </RutaConPermiso>
        ),
      },
      {
        path: 'firmas-pendientes',
        element: (
          <RutaConPermiso cualquieraDe={FIRMA_DEL_DISTRIBUTIVO}>
            <FirmasPendientes />
          </RutaConPermiso>
        ),
      },
      {
        path: 'consolidado',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DEL_PANEL}>
            <Consolidado />
          </RutaConPermiso>
        ),
      },
      {
        path: 'oferta',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LA_OFERTA}>
            <Oferta />
          </RutaConPermiso>
        ),
      },
      {
        path: 'actividades',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LA_OFERTA}>
            <Actividades />
          </RutaConPermiso>
        ),
      },
      {
        path: 'docentes',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LOS_DOCENTES}>
            <Docentes />
          </RutaConPermiso>
        ),
      },
      {
        path: 'cargos',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LOS_DOCENTES}>
            <Cargos />
          </RutaConPermiso>
        ),
      },
      {
        path: 'proyectos',
        element: (
          <RutaConPermiso cualquieraDe={LECTURA_DE_LOS_PROYECTOS}>
            <Proyectos />
          </RutaConPermiso>
        ),
      },
      {
        path: 'plantillas',
        element: (
          <RutaConPermiso cualquieraDe={DESCARGA_DE_PLANTILLAS}>
            <Plantillas />
          </RutaConPermiso>
        ),
      },
      {
        path: 'bitacora',
        element: (
          <RutaConPermiso funcionalidad="BITACORA" tipo="LECTURA">
            <Bitacora />
          </RutaConPermiso>
        ),
      },
      {
        path: 'mi-distributivo',
        element: (
          <RutaConPermiso funcionalidad="MI_DISTRIBUTIVO" tipo="LECTURA">
            <MiDistributivo />
          </RutaConPermiso>
        ),
      },
      {
        path: 'reportes',
        element: (
          <RutaConPermiso funcionalidad="REPORTES" tipo="LECTURA">
            <Reportes />
          </RutaConPermiso>
        ),
      },
      {
        path: 'acuses',
        element: (
          <RutaConPermiso funcionalidad="ACUSES" tipo="LECTURA">
            <Acuses />
          </RutaConPermiso>
        ),
      },
      {
        path: 'exportacion-siga',
        element: (
          <RutaConPermiso cualquieraDe={EXPORTACION_A_SIGA}>
            <Siga />
          </RutaConPermiso>
        ),
      },
      {
        path: 'preparacion',
        element: (
          <RutaConPermiso cualquieraDe={PREPARACION_DEL_PERIODO}>
            <Preparacion />
          </RutaConPermiso>
        ),
      },
    ],
  },
  { path: '*', element: <NoEncontrada /> },
];
