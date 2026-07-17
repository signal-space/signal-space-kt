package io.github.signalspace

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public const val SPEC_VERSION: String = "0.4.0"
public val SUPPORTED_VERSIONS: List<String> = listOf("0.2.0", "0.3.0", "0.4.0")

public enum class AuthorityLevel {
    @SerialName("local")
    Local,

    @SerialName("advisory")
    Advisory,

    @SerialName("gated")
    Gated,

    @SerialName("direct")
    Direct,
}

public enum class StateClass {
    @SerialName("observation")
    Observation,

    @SerialName("recommendation")
    Recommendation,

    @SerialName("action")
    Action,
}

public enum class NodeFamily {
    @SerialName("source")
    Source,

    @SerialName("transform")
    Transform,

    @SerialName("memory")
    Memory,

    @SerialName("decision")
    Decision,

    @SerialName("gate")
    Gate,

    @SerialName("output")
    Output,
}

public enum class PortDirection {
    @SerialName("in")
    In,

    @SerialName("out")
    Out,
}

public enum class PortDtype {
    @SerialName("scalar")
    Scalar,

    @SerialName("vector")
    Vector,

    @SerialName("event")
    Event,

    @SerialName("window")
    Window,

    @SerialName("decision")
    Decision,

    @SerialName("label")
    Label,
}

public enum class IoDirection {
    @SerialName("ingress")
    Ingress,

    @SerialName("egress")
    Egress,
}

public enum class IoTransport {
    @SerialName("webhook")
    Webhook,

    @SerialName("websocket")
    Websocket,

    @SerialName("file_tail")
    FileTail,

    @SerialName("timer")
    Timer,

    @SerialName("stdin_jsonl")
    StdinJsonl,

    @SerialName("exec")
    Exec,

    @SerialName("notify")
    Notify,

    @SerialName("mcp")
    Mcp,
}

@Serializable
public data class StateTransition(
    val from: String,
    val event: String,
    val to: String,
)

@Serializable
public data class StateChart(
    val states: List<String> = emptyList(),
    val initial: String,
    val current: String? = null,
    val transitions: List<StateTransition> = emptyList(),
) {
    public fun containsState(state: String): Boolean = state in states

    public fun transition(from: String, event: String): String? =
        transitions.firstOrNull { it.from == from && it.event == event }?.to

    public fun effectiveCurrent(): String = current ?: initial
}

@Serializable
public data class PortSpec(
    val id: String,
    val direction: PortDirection,
    val dtype: PortDtype,
    val name: String? = null,
    val required: Boolean = false,
)

@Serializable
public data class StreamTelemetry(
    @SerialName("rate_hz")
    val rateHz: Double? = null,
    @SerialName("latency_ms")
    val latencyMs: Double? = null,
    @SerialName("freshness_ms")
    val freshnessMs: Double? = null,
    @SerialName("last_value_preview")
    val lastValuePreview: JsonElement? = null,
    @SerialName("distribution_hint")
    val distributionHint: JsonElement? = null,
    @SerialName("missing_data")
    val missingData: Boolean = false,
)

@Serializable
public data class IoBinding(
    val direction: IoDirection,
    val transport: IoTransport,
    val endpoint: String? = null,
    val format: String? = null,
    @SerialName("schema_ref")
    val schemaRef: String? = null,
    @SerialName("auth_ref")
    val authRef: String? = null,
)

@Serializable
public data class SignalSpaceDocument(
    @SerialName("schema_version")
    val schemaVersion: String,
    val graph: SignalGraph,
)

@Serializable
public data class SignalGraph(
    val id: String,
    val name: String? = null,
    val source: String? = null,
    val nodes: List<SignalNode>,
    val edges: List<SignalEdge>,
    val timeline: List<TimelineEvent>,
    @SerialName("intent_modules")
    val intentModules: List<IntentModule>,
    @SerialName("allowed_intents")
    val allowedIntents: List<String> = emptyList(),
    val authority: Authority,
    val category: String? = null,
    val tags: List<String> = emptyList(),
)

@Serializable
public data class SignalNode(
    val id: String,
    val family: NodeFamily,
    val mode: String? = null,
    val label: String? = null,
    val authority: Authority,
    val state: NodeState,
    val decision: DecisionEnvelope? = null,
    @SerialName("allowed_modules")
    val allowedModules: List<String> = emptyList(),
    @SerialName("allowed_intents")
    val allowedIntents: List<String> = emptyList(),
    @SerialName("state_chart")
    val stateChart: StateChart? = null,
    val ports: List<PortSpec> = emptyList(),
    @SerialName("io_binding")
    val ioBinding: IoBinding? = null,
)

@Serializable
public data class NodeState(
    val summary: String,
    val fields: List<StateField> = emptyList(),
)

@Serializable
public data class StateField(
    val id: String,
    @SerialName("state_class")
    val stateClass: StateClass,
    val writable: Boolean,
    val derived: Boolean = false,
    val value: JsonElement? = null,
)

@Serializable
public data class SignalEdge(
    val id: String,
    @SerialName("from")
    val fromNode: String,
    @SerialName("to")
    val toNode: String,
    val label: String? = null,
    @SerialName("from_port")
    val fromPort: String? = null,
    @SerialName("to_port")
    val toPort: String? = null,
    @SerialName("stream_telemetry")
    val streamTelemetry: StreamTelemetry? = null,
)

@Serializable
public data class TimelineEvent(
    val id: String,
    val kind: String,
    @SerialName("state_class")
    val stateClass: StateClass,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("node_id")
    val nodeId: String,
    val payload: JsonObject? = null,
    @SerialName("run_id")
    val runId: String? = null,
    @SerialName("decision_id")
    val decisionId: String? = null,
)

@Serializable
public data class DecisionEnvelope(
    val id: String,
    val mode: String,
    val capabilities: List<String> = emptyList(),
    val inputs: List<String> = emptyList(),
    @SerialName("output_schema")
    val outputSchema: JsonObject? = null,
    val confidence: Double? = null,
    @SerialName("proposed_intents")
    val proposedIntents: List<SurfaceIntent> = emptyList(),
    val authority: AuthorityLevel,
)

@Serializable
public data class SurfaceIntent(
    val id: String,
    @SerialName("type")
    val type: String,
    val target: Target,
    val payload: JsonObject,
    val actor: String,
    val authority: AuthorityLevel,
    @SerialName("created_at")
    val createdAt: String,
    val reason: String? = null,
)

@Serializable
public data class Target(
    val kind: String,
    val id: String,
)

@Serializable
public data class Authority(
    val default: AuthorityLevel,
    @SerialName("by_intent")
    val byIntent: Map<String, AuthorityLevel> = emptyMap(),
    val owner: String? = null,
    val boundary: String? = null,
    @SerialName("requires_approval")
    val requiresApproval: Boolean = false,
)

@Serializable
public data class IntentModule(
    val id: String,
    val version: String,
    val capability: String? = null,
    val intents: List<IntentSchema> = emptyList(),
)

@Serializable
public data class IntentSchema(
    @SerialName("type")
    val type: String,
    val authority: AuthorityLevel,
    @SerialName("target_families")
    val targetFamilies: List<String> = emptyList(),
    @SerialName("payload_schema")
    val payloadSchema: JsonObject? = null,
)

public class SignalSpaceValidationException(message: String) : IllegalArgumentException(message)

private val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

public fun decodeDocument(text: String): SignalSpaceDocument =
    json.decodeFromString<SignalSpaceDocument>(text)

public fun encodeDocument(document: SignalSpaceDocument): String =
    json.encodeToString(SignalSpaceDocument.serializer(), document)

public fun validateDocument(document: SignalSpaceDocument): SignalSpaceDocument {
    if (document.schemaVersion !in SUPPORTED_VERSIONS) {
        throw SignalSpaceValidationException("unsupported spec version: ${document.schemaVersion}")
    }

    val nodesById = mutableMapOf<String, SignalNode>()
    document.graph.nodes.forEach { node ->
        if (nodesById.put(node.id, node) != null) {
            throw SignalSpaceValidationException("duplicate node id: ${node.id}")
        }
        node.state.fields.forEach { field ->
            if (field.derived && field.writable) {
                throw SignalSpaceValidationException("derived field cannot be writable: ${field.id}")
            }
        }
        if (
            "trainable_model.lifecycle" in node.allowedModules &&
            node.decision?.capabilities?.contains("trainable_model.lifecycle") != true
        ) {
            throw SignalSpaceValidationException(
                "trainable lifecycle advertised without decision capability: ${node.id}",
            )
        }
        node.decision?.proposedIntents?.forEach { intent ->
            if (intent.authority == AuthorityLevel.Direct && !grantsDirectAuthority(node, intent)) {
                throw SignalSpaceValidationException(
                    "proposed intent upgrades to direct authority: ${intent.id}",
                )
            }
        }
        node.stateChart?.let { validateStateChart(node.id, it) }
        validatePorts(node)
        validateIoBinding(node)
    }

    val edgeIds = mutableSetOf<String>()
    document.graph.edges.forEach { edge ->
        if (!edgeIds.add(edge.id)) {
            throw SignalSpaceValidationException("duplicate edge id: ${edge.id}")
        }
        val fromNode = nodesById[edge.fromNode]
            ?: throw SignalSpaceValidationException("edge has unknown endpoint: ${edge.id}")
        val toNode = nodesById[edge.toNode]
            ?: throw SignalSpaceValidationException("edge has unknown endpoint: ${edge.id}")
        validateEdgePorts(edge, fromNode, toNode)
    }

    return document
}

private fun grantsDirectAuthority(node: SignalNode, intent: SurfaceIntent): Boolean =
    node.authority.default == AuthorityLevel.Direct ||
        node.authority.byIntent[intent.type] == AuthorityLevel.Direct ||
        node.decision?.authority == AuthorityLevel.Direct

private fun validateStateChart(nodeId: String, chart: StateChart) {
    if (chart.states.isEmpty()) {
        throw SignalSpaceValidationException("state_chart has no states: $nodeId")
    }
    if (chart.initial !in chart.states) {
        throw SignalSpaceValidationException("state_chart initial state not in states: $nodeId")
    }
    if (chart.current != null && chart.current !in chart.states) {
        throw SignalSpaceValidationException("state_chart current state not in states: $nodeId")
    }
    chart.transitions.forEach { transition ->
        if (transition.from !in chart.states) {
            throw SignalSpaceValidationException("state_chart transition 'from' not in states: $nodeId")
        }
        if (transition.to !in chart.states) {
            throw SignalSpaceValidationException("state_chart transition 'to' not in states: $nodeId")
        }
    }
}

private fun validatePorts(node: SignalNode) {
    val seen = mutableSetOf<String>()
    for (port in node.ports) {
        if (!seen.add(port.id)) {
            throw SignalSpaceValidationException("duplicate port id: ${port.id} on node ${node.id}")
        }
    }
}

private fun validateIoBinding(node: SignalNode) {
    val binding = node.ioBinding ?: return
    when (binding.direction) {
        IoDirection.Ingress -> {
            if (node.family != NodeFamily.Source) {
                throw SignalSpaceValidationException(
                    "ingress io_binding only allowed on source nodes: ${node.id}",
                )
            }
        }
        IoDirection.Egress -> {
            if (node.family != NodeFamily.Gate && node.family != NodeFamily.Output) {
                throw SignalSpaceValidationException(
                    "egress io_binding only allowed on gate/output nodes: ${node.id}",
                )
            }
            if (node.authority.default == AuthorityLevel.Direct) {
                throw SignalSpaceValidationException(
                    "egress io_binding cannot carry direct authority: ${node.id}",
                )
            }
        }
    }
}

private fun validateEdgePorts(edge: SignalEdge, fromNode: SignalNode, toNode: SignalNode) {
    val fromPortId = edge.fromPort ?: return
    val fromPort = fromNode.ports.firstOrNull { it.id == fromPortId }
        ?: throw SignalSpaceValidationException("edge from_port not found on ${fromNode.id}: ${edge.id}")
    val toPortId = edge.toPort
        ?: throw SignalSpaceValidationException("edge names from_port but not to_port: ${edge.id}")
    val toPort = toNode.ports.firstOrNull { it.id == toPortId }
        ?: throw SignalSpaceValidationException("edge to_port not found on ${toNode.id}: ${edge.id}")
    if (fromPort.direction != PortDirection.Out) {
        throw SignalSpaceValidationException("edge from_port is not an output jack: ${edge.id}")
    }
    if (toPort.direction != PortDirection.In) {
        throw SignalSpaceValidationException("edge to_port is not an input jack: ${edge.id}")
    }
    if (fromPort.dtype != toPort.dtype) {
        throw SignalSpaceValidationException(
            "edge port dtype mismatch (${fromPort.dtype} -> ${toPort.dtype}): ${edge.id}",
        )
    }
}
