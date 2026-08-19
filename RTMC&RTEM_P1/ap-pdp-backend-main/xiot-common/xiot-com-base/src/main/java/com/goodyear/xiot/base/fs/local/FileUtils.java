package com.goodyear.xiot.base.fs.local;

import java.io.File;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:22
 */


public class FileUtils extends org.apache.commons.io.FileUtils{

	public static void isDir(String path){
		String[] paths = path.split("/");
		String filePath = "";
		for(int i = 0 ; i < paths.length ; i++){
			if(i == 0){
				filePath = paths[0];
			}else{
				filePath += "/" + paths[i];
			}
			creatDir(filePath);
		}
	}

	public static void creatDir(String filePath){
		File file = new File(filePath);
		if(!file.exists()){
			file.mkdir();
		}
	}
}
