package com.s8.tools.build;


public enum BuildPolicy {
	
	UPDATE_DEPENDENCIES {
		@Override
		public boolean isBuildValid(S8ModuleHandler moduleHandler) {
			return moduleHandler.isBuildUpToDate();
		}
	},
	
	MINIMAL {
		@Override
		public boolean isBuildValid(S8ModuleHandler moduleHandler) {
			return moduleHandler.hasProdClasses();
		}
	};
	
	
	
	public abstract boolean isBuildValid(S8ModuleHandler moduleHandler);
}
