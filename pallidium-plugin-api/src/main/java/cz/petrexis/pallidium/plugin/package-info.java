/**
 * The interface between a Pallidium Server and a download tool.
 *
 * <p>A plug-in is one JAR with a {@code META-INF/pallidium-plugin.json} ({@link cz.petrexis.pallidium.plugin.PluginDescriptor}) whose main class implements
 * {@link cz.petrexis.pallidium.plugin.DownloadPlugin}. It only talks to its tool; the host does every file operation.
 */
package cz.petrexis.pallidium.plugin;
