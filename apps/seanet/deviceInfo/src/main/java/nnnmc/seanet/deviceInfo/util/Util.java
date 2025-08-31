/**
 * Copyright (c) 2012, 2013, Huawei Technologies Co., Ltd.
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package nnnmc.seanet.deviceInfo.util;

import java.io.IOException;
import java.util.Base64;

import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.apache.http.entity.StringEntity;


/**
 * Convert String-to-byte and byte-to-String methods.
 */
public final class Util {
    /**
     * Read the name ascii byte[] from channel and convert to String.
     * @param data  current channel buffer
     * @return name string
     */
	public static String  get(String url) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		String resData = null;
		try {
			httpclient = HttpClients.createDefault();
			HttpGet requset = new HttpGet(url);			
			requset.addHeader("Accept","application/json");
			requset.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			response = httpclient.execute(requset);
			
			if(response.getStatusLine().getStatusCode() == 200) {
				if(response.getEntity().getContentLength() != 0) {			
					 resData = EntityUtils.toString(response.getEntity());
				}
			}
			
		} catch (Exception e) {
			System.out.print("\n"+e.getMessage());
		
		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
		}
		return resData;
	}
	
	public static int  post(String url,String jsonString) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;
		String resData = null;
		try {
			httpclient = HttpClients.createDefault();
			HttpPost post = new HttpPost(url);			
			post.addHeader("Content-Type","application/json");
			post.addHeader("Accept","application/json");
			post.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			StringEntity postingString = new StringEntity(jsonString,"utf-8");
			post.setEntity(postingString);
			response = httpclient.execute(post);	
			
		} catch (Exception e) {
			System.out.print("\n"+e.getMessage());
		
		} finally {
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
		}
		return response.getStatusLine().getStatusCode();
	}
	
	public static int  delete(String url) {
		CloseableHttpClient httpclient = null;
		CloseableHttpResponse response = null;

		try {
			httpclient = HttpClients.createDefault();
			HttpDelete delete = new HttpDelete(url);			
			delete.addHeader("Accept","application/json");
			delete.addHeader("Authorization", "Basic " + Base64.getUrlEncoder().encodeToString(("onos" + ":" + "RockAndRoll666!").getBytes()));
			response = httpclient.execute(delete);			
			
		} catch (Exception e) {
			System.out.print("\n"+e.getMessage());
		
		} finally {
			
			if(response != null) {
				try {
					response.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
			if(httpclient != null) {
				try {
					httpclient.close();
				} catch (IOException e) {
					System.out.print("\n"+e.getMessage());
				}
			}
		}
		return response.getStatusLine().getStatusCode();
	}

}
