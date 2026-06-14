package com.s8.meta.build;


@FunctionalInterface
public interface BuildPolicy {
	
	
	public final static BuildPolicy FORCE_REBUILD = new BuildPolicy() {
		
		@Override
		public boolean isBuildingRequired(S8ModuleBuilder moduleBuilder) {
			return moduleBuilder.hasDevSources() && !moduleBuilder.isBuilt();
		}
	};
	
	
	public final static BuildPolicy LAZY_BUILD = new BuildPolicy() {
		
		@Override
		public boolean isBuildingRequired(S8ModuleBuilder moduleBuilder) {
			return !moduleBuilder.hasProdClasses();
		}
	};
	

	public boolean isBuildingRequired(S8ModuleBuilder moduleBuilder);
	
}
