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

        assertEquals(SPEC_VERSION, document.schemaVersion)
        assertEquals("agent_doc.supervisor", decodeDocument(encodeDocument(document)).graph.id)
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
}
