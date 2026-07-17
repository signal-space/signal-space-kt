package io.github.signalspace

import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SignalSpaceTest {
    private val fixtures = Path.of("..", "signal-space-spec", "fixtures")

    @Test
    fun agentDocFixtureRoundTrips() {
        val document = validateDocument(
            decodeDocument(fixtures.resolve("agent_doc_supervisor.json").readText()),
        )

        assertTrue(document.schemaVersion in SUPPORTED_VERSIONS)
        assertEquals("agent_doc.supervisor", decodeDocument(encodeDocument(document)).graph.id)
    }

    @Test
    fun allSpecFixturesRoundTrip() {
        val names = listOf(
            "agent_doc_supervisor.json",
            "patchboard_attention_router.json",
            "patchboard_io_rack.json",
            "patchboard_supervisor.json",
            "patchboard_webhook_triage.json",
            "patchboard_scheduled_anomaly.json",
            "patchboard_event_fanout.json",
        )
        for (name in names) {
            val document = validateDocument(decodeDocument(fixtures.resolve(name).readText()))
            assertTrue(document.schemaVersion in SUPPORTED_VERSIONS)
            assertTrue(document.graph.id.isNotBlank())
        }
    }

    @Test
    fun workflowTemplateFixturesCarryCategoryAndTags() {
        val templates = listOf(
            "patchboard_webhook_triage.json",
            "patchboard_scheduled_anomaly.json",
            "patchboard_event_fanout.json",
        )
        for (name in templates) {
            val document = validateDocument(decodeDocument(fixtures.resolve(name).readText()))
            assertEquals(SPEC_VERSION, document.schemaVersion)
            assertEquals("workflow_template", document.graph.category)
            assertTrue(document.graph.tags.isNotEmpty())
            assertTrue(document.graph.nodes.none { it.authority.default == AuthorityLevel.Direct })
        }
    }

    @Test
    fun patchboardFixtureExposesTrainableModelCapability() {
        val document = validateDocument(
            decodeDocument(fixtures.resolve("patchboard_attention_router.json").readText()),
        )

        assertTrue(
            document.graph.nodes.any { node ->
                "trainable_model.lifecycle" in node.allowedModules
            },
        )
    }

    @Test
    fun rejectsUnknownEdgeEndpoint() {
        val document = decodeDocument(fixtures.resolve("agent_doc_supervisor.json").readText())
        val broken = document.copy(
            graph = document.graph.copy(
                edges = document.graph.edges.mapIndexed { index, edge ->
                    if (index == 0) edge.copy(fromNode = "missing") else edge
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("unknown endpoint"))
    }

    @Test
    fun rejectsSilentDirectAuthorityEscalation() {
        val document = decodeDocument(fixtures.resolve("agent_doc_supervisor.json").readText())
        val broken = document.copy(
            graph = document.graph.copy(
                nodes = document.graph.nodes.map { node ->
                    if (node.id == "agent.perceptron") {
                        node.copy(
                            decision = node.decision!!.copy(
                                proposedIntents =
                                    node.decision.proposedIntents.mapIndexed { index, intent ->
                                        if (index == 0) {
                                            intent.copy(authority = AuthorityLevel.Direct)
                                        } else {
                                            intent
                                        }
                                    },
                            ),
                        )
                    } else {
                        node
                    }
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("direct authority"))
    }

    @Test
    fun rejectsUnsupportedSpecVersion() {
        val document = decodeDocument(fixtures.resolve("agent_doc_supervisor.json").readText())
        val broken = document.copy(schemaVersion = "1.0.0")

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("unsupported spec version"))
    }

    @Test
    fun rejectsIngressIoBindingOnNonSourceNode() {
        val document = decodeDocument(fixtures.resolve("patchboard_io_rack.json").readText())
        val ingressBinding = document.graph.nodes
            .first { it.ioBinding?.direction == IoDirection.Ingress }
            .ioBinding!!
        val broken = document.copy(
            graph = document.graph.copy(
                nodes = document.graph.nodes.map { node ->
                    if (node.family == NodeFamily.Transform) node.copy(ioBinding = ingressBinding) else node
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("ingress io_binding only allowed on source"))
    }

    @Test
    fun rejectsEgressIoBindingWithDirectAuthority() {
        val document = decodeDocument(fixtures.resolve("patchboard_io_rack.json").readText())
        val broken = document.copy(
            graph = document.graph.copy(
                nodes = document.graph.nodes.map { node ->
                    if (node.ioBinding?.direction == IoDirection.Egress) {
                        node.copy(authority = node.authority.copy(default = AuthorityLevel.Direct))
                    } else {
                        node
                    }
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("egress io_binding cannot carry direct authority"))
    }

    @Test
    fun rejectsEdgePortDtypeMismatch() {
        val document = decodeDocument(fixtures.resolve("patchboard_attention_router.json").readText())
        val typedEdge = document.graph.edges.first { it.fromPort != null }
        val broken = document.copy(
            graph = document.graph.copy(
                nodes = document.graph.nodes.map { node ->
                    if (node.id == typedEdge.fromNode) {
                        node.copy(
                            ports = node.ports.map { port ->
                                if (port.id == typedEdge.fromPort) {
                                    port.copy(dtype = PortDtype.Scalar)
                                } else {
                                    port
                                }
                            },
                        )
                    } else {
                        node
                    }
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("port dtype mismatch"))
    }

    @Test
    fun rejectsDuplicatePortId() {
        val document = decodeDocument(fixtures.resolve("patchboard_attention_router.json").readText())
        val broken = document.copy(
            graph = document.graph.copy(
                nodes = document.graph.nodes.map { node ->
                    if (node.ports.isNotEmpty()) {
                        node.copy(ports = node.ports + node.ports.first())
                    } else {
                        node
                    }
                },
            ),
        )

        val error = assertFailsWith<SignalSpaceValidationException> {
            validateDocument(broken)
        }
        assertTrue(error.message!!.contains("duplicate port id"))
    }
}
