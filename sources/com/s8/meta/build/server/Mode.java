package com.s8.meta.build.server;

public enum Mode {

	SEND_HEAD {
		@Override
		public boolean isReading() {
			return false;
		}

		@Override
		public boolean isWriting() {
			return true;
		}
	}, 
	
	SEND_BODY {
		@Override
		public boolean isReading() {
			return false;
		}

		@Override
		public boolean isWriting() {
			return true;
		}
	}, 
	
	RECEIVE_HEAD {
		@Override
		public boolean isReading() {
			return true;
		}

		@Override
		public boolean isWriting() {
			return false;
		}
	}, 
	
	RECEIVE_BODY {
		@Override
		public boolean isReading() {
			return true;
		}

		@Override
		public boolean isWriting() {
			return false;
		}
	};

	public abstract boolean isReading();

	public abstract boolean isWriting();
}
