package com.s8.meta.tests;

import java.io.IOException;

import com.s8.meta.build.server.AgentServer;

public class RunAgentServer02 {

	public static void main(String[] args) throws IOException {

		AgentServer server = new AgentServer(3000, true);
		server.run();

	}

}
