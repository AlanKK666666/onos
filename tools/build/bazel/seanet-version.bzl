def generate_seanet_version_impl(ctx):
    # 获取当前工程的 WORKSPACE 目录路径
    workspace_path = ctx.attr.path
    output_file = ctx.actions.declare_file("seanet.version")

    # 执行命令获取版本信息
    cmd = "(if [ -f %s ];then rm -rf %s;fi \n\
            git -C %s rev-parse --abbrev-ref HEAD | grep -v HEAD || \
            git -C %s describe --exact-match HEAD || \
            git -C %s rev-parse HEAD)" % (output_file.path,output_file.path, workspace_path,workspace_path,workspace_path)
    cmd_str = "%s > %s" % (cmd, output_file.path)

    # 输出文件路径
    # output_path = ctx.outputs.outs[0].path

    # 执行命令并将输出写入文件
    ctx.actions.run_shell(
        outputs=[output_file],
        command =  cmd_str,
        progress_message="Generating seanet.version",
    )
    return [DefaultInfo(files = depset([output_file]))]

generate_seanet_version = rule(
    implementation = generate_seanet_version_impl,
    attrs = {
       "path": attr.string()
    },
)
