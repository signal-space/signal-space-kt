package io.github.signalspace

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public const val SPEC_VERSION: String = "0.1.0"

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
    if (document.schemaVersion != SPEC_VERSION) {
        throw SignalSpaceValidationException("unsupported spec version: ${document.schemaVersion}")
    }

    val nodeIds = mutableSetOf<String>()
    document.graph.nodes.forEach { node ->
        if (!nodeIds.add(node.id)) {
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
    }

    val edgeIds = mutableSetOf<String>()
    document.graph.edges.forEach { edge ->
        if (!edgeIds.add(edge.id)) {
            throw SignalSpaceValidationException("duplicate edge id: ${edge.id}")
        }
        if (edge.fromNode !in nodeIds || edge.toNode !in nodeIds) {
            throw SignalSpaceValidationException("edge has unknown endpoint: ${edge.id}")
        }
    }

    return document
}

private fun grantsDirectAuthority(node: SignalNode, intent: SurfaceIntent): Boolean =
    node.authority.default == AuthorityLevel.Direct ||
        node.authority.byIntent[intent.type] == AuthorityLevel.Direct ||
        node.decision?.authority == AuthorityLevel.Direct
