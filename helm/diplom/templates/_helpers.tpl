{{- define "diplom.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "diplom.fullname" -}}
{{- if .Values.fullnameOverride -}}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- $name := include "diplom.name" . -}}
{{- if contains $name .Release.Name -}}
{{- .Release.Name | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" -}}
{{- end -}}
{{- end -}}
{{- end -}}

{{- define "diplom.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "diplom.componentFullname" -}}
{{- printf "%s-%s" (include "diplom.fullname" .root) .component | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "diplom.labels" -}}
helm.sh/chart: {{ include "diplom.chart" . }}
app.kubernetes.io/name: {{ include "diplom.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end -}}

{{- define "diplom.componentLabels" -}}
{{ include "diplom.labels" .root }}
app.kubernetes.io/component: {{ .component }}
{{- end -}}

{{- define "diplom.componentSelectorLabels" -}}
app.kubernetes.io/name: {{ include "diplom.name" .root }}
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/component: {{ .component }}
{{- end -}}

{{- define "diplom.serverDatabaseSecretName" -}}
{{- if .Values.server.database.createSecret -}}
{{- include "diplom.componentFullname" (dict "root" . "component" "server-db") -}}
{{- else -}}
{{- .Values.server.database.existingSecret -}}
{{- end -}}
{{- end -}}

{{- define "diplom.remoteDesktopSecretName" -}}
{{- if .Values.remoteDesktop.secret.createSecret -}}
{{- include "diplom.componentFullname" (dict "root" . "component" "remote-desktop") -}}
{{- else -}}
{{- .Values.remoteDesktop.secret.existingSecret -}}
{{- end -}}
{{- end -}}

{{- define "diplom.serverSecretEnvName" -}}
{{- if .Values.server.secretEnv.createSecret -}}
{{- include "diplom.componentFullname" (dict "root" . "component" "server-secrets") -}}
{{- else -}}
{{- .Values.server.secretEnv.existingSecret -}}
{{- end -}}
{{- end -}}

{{- define "diplom.serverPvcName" -}}
{{- if .Values.server.persistence.existingClaim -}}
{{- .Values.server.persistence.existingClaim -}}
{{- else -}}
{{- include "diplom.componentFullname" (dict "root" . "component" "software-install-storage") -}}
{{- end -}}
{{- end -}}
